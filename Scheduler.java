import java.util.*;

/**
 * Scheduler.java
 * Implements three non-preemptive CPU scheduling algorithms:
 *   1. FCFS  – First Come First Serve
 *   2. SJF   – Shortest Job First (non-preemptive)
 *   3. AI    – Exponential-averaging burst-time prediction
 *
 * All algorithms operate on copies of the input list so the original
 * Process objects are never mutated.
 */
public class Scheduler {

    /** Alpha for exponential averaging: τ(n+1) = α·t(n) + (1-α)·τ(n) */
    private static final double ALPHA = 0.5;

    // ─────────────────────────────────────────────────────────────────────────
    // 1. FCFS
    // ─────────────────────────────────────────────────────────────────────────

    public ScheduleResult runFCFS(List<Process> input) {
        List<Process> procs = deepCopy(input);
        // Sort by arrival time; ties broken by PID
        procs.sort(Comparator.comparingInt(Process::getArrivalTime)
                             .thenComparingInt(Process::getPid));

        List<GanttEntry> gantt = new ArrayList<>();
        int currentTime = 0;

        for (Process p : procs) {
            // CPU idles if it must wait for next process to arrive
            if (currentTime < p.getArrivalTime()) {
                gantt.add(new GanttEntry(-1, currentTime, p.getArrivalTime()));
                currentTime = p.getArrivalTime();
            }
            int start = currentTime;
            int end   = currentTime + p.getBurstTime();

            p.setStartTime(start);
            p.setCompletionTime(end);
            p.setTurnaroundTime(end - p.getArrivalTime());
            p.setWaitingTime(p.getTurnaroundTime() - p.getBurstTime());

            gantt.add(new GanttEntry(p.getPid(), start, end));
            currentTime = end;
        }

        return new ScheduleResult("FCFS", procs, gantt);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 2. SJF (Non-Preemptive)
    // ─────────────────────────────────────────────────────────────────────────

    public ScheduleResult runSJF(List<Process> input) {
        List<Process> procs     = deepCopy(input);
        List<Process> remaining = new ArrayList<>(procs);
        List<Process> order     = new ArrayList<>();
        List<GanttEntry> gantt  = new ArrayList<>();
        int currentTime = 0;

        while (!remaining.isEmpty()) {
            // Collect all processes that have arrived
            final int t = currentTime;
            List<Process> ready = new ArrayList<>();
            for (Process p : remaining) {
                if (p.getArrivalTime() <= t) ready.add(p);
            }

            if (ready.isEmpty()) {
                // Fast-forward to next arrival
                int nextArrival = remaining.stream()
                        .mapToInt(Process::getArrivalTime).min().getAsInt();
                gantt.add(new GanttEntry(-1, currentTime, nextArrival));
                currentTime = nextArrival;
                continue;
            }

            // Pick shortest burst; tie-break by arrival then PID
            ready.sort(Comparator.comparingInt(Process::getBurstTime)
                                 .thenComparingInt(Process::getArrivalTime)
                                 .thenComparingInt(Process::getPid));
            Process p = ready.get(0);
            remaining.remove(p);

            int start = currentTime;
            int end   = currentTime + p.getBurstTime();
            p.setStartTime(start);
            p.setCompletionTime(end);
            p.setTurnaroundTime(end - p.getArrivalTime());
            p.setWaitingTime(p.getTurnaroundTime() - p.getBurstTime());

            gantt.add(new GanttEntry(p.getPid(), start, end));
            order.add(p);
            currentTime = end;
        }

        return new ScheduleResult("SJF", order, gantt);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 3. AI Scheduler – Exponential Averaging
    // ─────────────────────────────────────────────────────────────────────────

    public ScheduleResult runAI(List<Process> input) {
        List<Process> procs     = deepCopy(input);
        List<Process> remaining = new ArrayList<>(procs);
        List<Process> order     = new ArrayList<>();
        List<GanttEntry> gantt  = new ArrayList<>();

        // Initialise predicted burst = actual burst for every process
        // (τ₀ = t₀ assumption — common textbook default)
        // We maintain a global rolling prediction across executions
        double tau = procs.isEmpty() ? 0
                : procs.stream().mapToInt(Process::getBurstTime).average().orElse(0);

        int currentTime = 0;

        while (!remaining.isEmpty()) {
            final int t = currentTime;
            List<Process> ready = new ArrayList<>();
            for (Process p : remaining) {
                if (p.getArrivalTime() <= t) ready.add(p);
            }

            if (ready.isEmpty()) {
                int nextArrival = remaining.stream()
                        .mapToInt(Process::getArrivalTime).min().getAsInt();
                gantt.add(new GanttEntry(-1, currentTime, nextArrival));
                currentTime = nextArrival;
                continue;
            }

            // Update each ready process's predicted burst using global tau
            for (Process p : ready) {
                double predicted = ALPHA * p.getBurstTime() + (1 - ALPHA) * tau;
                p.setPredictedBurstTime(predicted);
            }

            // Schedule the process with the smallest predicted burst
            ready.sort(Comparator.comparingDouble(Process::getPredictedBurstTime)
                                 .thenComparingInt(Process::getArrivalTime)
                                 .thenComparingInt(Process::getPid));
            Process p = ready.get(0);
            remaining.remove(p);

            int start = currentTime;
            int end   = currentTime + p.getBurstTime();
            p.setStartTime(start);
            p.setCompletionTime(end);
            p.setTurnaroundTime(end - p.getArrivalTime());
            p.setWaitingTime(p.getTurnaroundTime() - p.getBurstTime());

            gantt.add(new GanttEntry(p.getPid(), start, end));
            order.add(p);

            // Update global tau after actual execution
            tau = ALPHA * p.getBurstTime() + (1 - ALPHA) * tau;
            currentTime = end;
        }

        return new ScheduleResult("AI Scheduler", order, gantt);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Utility
    // ─────────────────────────────────────────────────────────────────────────

    private List<Process> deepCopy(List<Process> original) {
        List<Process> copy = new ArrayList<>();
        for (Process p : original) copy.add(p.copy());
        return copy;
    }
}
