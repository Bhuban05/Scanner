package com.example.Scanner.scanner.nmap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Runs nmap against a single host and parses its XML output.
 * Arguments are passed as a list (no shell), so a crafted target cannot inject options.
 */
@Component
public class NmapClient {

    private static final Logger log = LoggerFactory.getLogger(NmapClient.class);

    /** Hard cap on the whole nmap process, independent of nmap's own host timeout. */
    static final int PROCESS_TIMEOUT_SECONDS = 120;

    /** top-100 TCP connect scan with light version detection: a few seconds to about a minute. */
    static final List<String> BASE_ARGS = List.of(
            "nmap", "-sT", "-Pn", "-T4", "-sV", "--version-intensity", "0",
            "--open", "--top-ports", "100", "--host-timeout", "90s", "-oX", "-");

    /**
     * Scans {@code host} and returns the parsed result.
     *
     * @throws IllegalStateException when nmap cannot run, times out, or its output cannot be parsed
     */
    public NmapResult scan(String host) {
        List<String> command = new ArrayList<>(BASE_ARGS);
        command.add(host);
        log.info("Starting nmap against {}", host);
        long startedAt = System.currentTimeMillis();

        try {
            Process process = new ProcessBuilder(command)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();

            // Drain stdout on its own thread so a large report can never fill the pipe and deadlock.
            java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream();
            Thread reader = new Thread(() -> {
                try (var in = process.getInputStream()) {
                    in.transferTo(buffer);
                } catch (IOException ignored) {
                    // process ended; whatever was read is used below
                }
            }, "nmap-stdout");
            reader.setDaemon(true);
            reader.start();

            boolean finished = process.waitFor(PROCESS_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                reader.join(2000);
                throw new IllegalStateException("The scan timed out after " + PROCESS_TIMEOUT_SECONDS + " seconds.");
            }
            reader.join(5000);

            String xml = buffer.toString(StandardCharsets.UTF_8);
            if (!xml.contains("<nmaprun")) {
                String hint = xml.isBlank()
                        ? "nmap produced no output. Is nmap installed and on PATH?"
                        : xml.strip().lines().findFirst().orElse("");
                throw new IllegalStateException("nmap failed: " + hint);
            }
            NmapResult result = parse(xml);
            log.info("nmap finished for {} in {} ms ({} open ports)",
                    host, System.currentTimeMillis() - startedAt, result.openPorts().size());
            return result;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("The scan was interrupted.");
        } catch (IOException e) {
            throw new IllegalStateException("Could not run nmap: " + e.getMessage());
        }
    }

    private NmapResult parse(String xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            // nmap output is trusted (we produced it), but still disable external entity resolution.
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setExpandEntityReferences(false);
            Document doc = factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));

            Element hostElement = firstElement(doc, "host");
            if (hostElement == null) {
                throw new IllegalStateException("nmap reported no host result.");
            }

            String ipAddress = null;
            NodeList addresses = hostElement.getElementsByTagName("address");
            for (int i = 0; i < addresses.getLength(); i++) {
                Element address = (Element) addresses.item(i);
                String addr = address.getAttribute("addr");
                if (addr.isBlank()) continue;
                if ("ipv4".equals(address.getAttribute("addrtype"))) {
                    ipAddress = addr;
                    break;
                }
                if (ipAddress == null) ipAddress = addr;
            }

            String hostStatus = null;
            NodeList statuses = hostElement.getElementsByTagName("status");
            if (statuses.getLength() > 0) {
                hostStatus = ((Element) statuses.item(0)).getAttribute("state");
            }

            String hostname = null;
            NodeList hostnames = hostElement.getElementsByTagName("hostname");
            for (int i = 0; i < hostnames.getLength(); i++) {
                Element el = (Element) hostnames.item(i);
                String name = el.getAttribute("name");
                if (name.isBlank()) continue;
                hostname = name;
                if ("user".equals(el.getAttribute("type"))) break;
            }

            List<NmapResult.Port> openPorts = new ArrayList<>();
            NodeList portElements = hostElement.getElementsByTagName("port");
            for (int i = 0; i < portElements.getLength(); i++) {
                Element portElement = (Element) portElements.item(i);
                if (!"open".equals(childAttribute(portElement, "state", "state"))) continue;
                Element service = childElement(portElement, "service");
                openPorts.add(new NmapResult.Port(
                        Integer.parseInt(portElement.getAttribute("portid")),
                        portElement.getAttribute("protocol"),
                        "open",
                        attribute(service, "name"),
                        attribute(service, "product"),
                        attribute(service, "version")));
            }
            openPorts.sort(Comparator.comparingInt(NmapResult.Port::portNumber));
            return new NmapResult(ipAddress, hostname, hostStatus, openPorts);
        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new IllegalStateException("Could not parse nmap output: " + e.getMessage());
        } catch (NumberFormatException e) {
            throw new IllegalStateException("nmap output contained an unexpected port number.");
        }
    }

    private static Element firstElement(Document doc, String tag) {
        NodeList list = doc.getElementsByTagName(tag);
        return list.getLength() == 0 ? null : (Element) list.item(0);
    }

    private static Element childElement(Element parent, String tag) {
        var children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            if (children.item(i) instanceof Element el && tag.equals(el.getTagName())) return el;
        }
        return null;
    }

    private static String childAttribute(Element parent, String tag, String attribute) {
        Element child = childElement(parent, tag);
        return child == null ? null : child.getAttribute(attribute);
    }

    private static String attribute(Element element, String name) {
        if (element == null) return null;
        String value = element.getAttribute(name);
        return value.isBlank() ? null : value;
    }
}
