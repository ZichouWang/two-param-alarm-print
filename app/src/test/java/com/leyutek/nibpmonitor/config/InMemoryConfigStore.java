package com.leyutek.nibpmonitor.config;

/** Test double: a ConfigStore whose read/write calls can be counted and made to fail. */
final class InMemoryConfigStore implements ConfigStore {
    String value;
    boolean failRead;
    boolean failWrite;
    int readCalls;
    int writeCalls;

    @Override
    public String read() {
        readCalls++;
        if (failRead) throw new IllegalStateException("simulated read failure");
        return value;
    }

    @Override
    public boolean write(String snapshot) {
        writeCalls++;
        if (failWrite) return false;
        value = snapshot;
        return true;
    }
}
