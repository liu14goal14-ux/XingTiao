package io.github.oneuicontrol.app;

interface IShellService {
    void destroy() = 16777114;
    String exec(String command) = 1;
    // Output followed by a trailer line "@@EXIT=<code>@@"; code -2 = timeout, -1 = could not start.
    String execChecked(String command, int timeoutSec) = 2;
}
