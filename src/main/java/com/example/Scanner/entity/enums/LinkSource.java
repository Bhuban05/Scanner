package com.example.Scanner.entity.enums;

/** Where a network link came from. Only these two sources are allowed; links are never guessed. */
public enum LinkSource {
    /** Seen in scanner evidence, e.g. a traceroute hop. */
    DISCOVERED,
    /** Entered by an analyst who knows the network layout. */
    MODELLED
}
