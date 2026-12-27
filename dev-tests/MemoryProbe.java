import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;

/** Loads N ONNX sessions and holds them so the OS working set can be measured externally. */
public class MemoryProbe {
    public static void main(String[] args) throws Exception {
        String model = args[0];
        int n = Integer.parseInt(args[1]);
        int holdSeconds = Integer.parseInt(args[2]);
        OrtEnvironment env = OrtEnvironment.getEnvironment();
        OrtSession.SessionOptions opts = new OrtSession.SessionOptions();
        opts.setIntraOpNumThreads(2);
        List<OrtSession> sessions = new ArrayList<>();
        long t0 = System.nanoTime();
        for (int i = 0; i < n; i++) {
            sessions.add(env.createSession(model, opts));
        }
        long ms = (System.nanoTime() - t0) / 1_000_000L;
        com.sun.management.OperatingSystemMXBean os =
                (com.sun.management.OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
        System.out.println("sessions=" + sessions.size());
        System.out.println("pid=" + ProcessHandle.current().pid());
        System.out.println("loadMs=" + ms);
        System.out.println("committedMB=" + (os.getCommittedVirtualMemorySize() / 1048576L));
        System.out.println("READY");
        System.out.flush();
        Thread.sleep(holdSeconds * 1000L);
        for (OrtSession s : sessions) {
            s.close();
        }
    }
}
