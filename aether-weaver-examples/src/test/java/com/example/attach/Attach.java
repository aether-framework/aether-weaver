// @start region="attach-the-agent-to-a-running-jvm-tool"
package com.example.attach;

import com.sun.tools.attach.VirtualMachine;

public final class Attach {

    public static void main(String[] args) throws Exception {
        String pid = args[0];
        String agentJar = args[1];
        String options = args.length > 2 ? args[2] : null;
        VirtualMachine jvm = VirtualMachine.attach(pid);
        try {
            jvm.loadAgent(agentJar, options);
        } finally {
            jvm.detach();
        }
    }
}
// @end
