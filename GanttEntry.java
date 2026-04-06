/**
 * GanttEntry.java
 * Represents one execution block in a Gantt chart.
 * Stores which process ran and during which time interval.
 */
public class GanttEntry {
    private int pid;       // -1 means CPU idle
    private int startTime;
    private int endTime;

    public GanttEntry(int pid, int startTime, int endTime) {
        this.pid       = pid;
        this.startTime = startTime;
        this.endTime   = endTime;
    }

    public int getPid()       { return pid; }
    public int getStartTime() { return startTime; }
    public int getEndTime()   { return endTime; }
    public int getDuration()  { return endTime - startTime; }

    public boolean isIdle()   { return pid == -1; }

    @Override
    public String toString() {
        String label = isIdle() ? "IDLE" : "P" + pid;
        return label + " [" + startTime + "→" + endTime + "]";
    }
}
