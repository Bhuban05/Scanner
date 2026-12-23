import { useCallback, useEffect, useState } from 'react'

/** Runs an async loader and tracks loading / error / data. `reload` re-runs it. */
export function useAsync(loader, deps = []) {
  const [state, setState] = useState({ data: null, error: null, loading: true })

  // eslint-disable-next-line react-hooks/exhaustive-deps
  const run = useCallback(loader, deps)

  const reload = useCallback(() => {
    let cancelled = false
    setState((s) => ({ ...s, loading: true, error: null }))
    run()
      .then((data) => !cancelled && setState({ data, error: null, loading: false }))
      .catch((error) => !cancelled && setState({ data: null, error, loading: false }))
    return () => { cancelled = true }
  }, [run])

  useEffect(() => reload(), [reload])
  return { ...state, reload }
}
