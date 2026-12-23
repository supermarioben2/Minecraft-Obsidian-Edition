package org.embeddedt.embeddium.impl.gl.profiling;

import it.unimi.dsi.fastutil.ints.IntArrayFIFOQueue;
import it.unimi.dsi.fastutil.objects.ObjectArrayFIFOQueue;
import static com.mitchej123.lwjgl.LWJGLServiceProvider.LWJGL;
import org.embeddedt.embeddium.impl.gl.lwjgl2.GL32C;
import org.embeddedt.embeddium.impl.gl.lwjgl2.GL33C;

import java.io.Closeable;

public class TimerQueryManager implements Closeable {
    private static final int INVALID_ID = -1;
    /**
     * The number of frames the timer query manager should wait before reading the data from the GPU.
     */
    private static final int QUERY_FRAME_LAG_COUNT = 3;

    // Obsidian Edition: a record in Celeritas, written as a Java 8 class.
    private static final class InFlightQuery {
        private final int startTime;
        private final int endTime;

        public InFlightQuery(int startTime, int endTime) {
            this.startTime = startTime;
            this.endTime = endTime;
        }

        public int startTime() {
            return this.startTime;
        }

        public int endTime() {
            return this.endTime;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof InFlightQuery)) return false;
            InFlightQuery other = (InFlightQuery) o;
            return this.startTime == other.startTime && this.endTime == other.endTime;
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(this.startTime, this.endTime);
        }

        @Override
        public String toString() {
            return "InFlightQuery[" + "startTime=" + this.startTime + ", " + "endTime=" + this.endTime + "]";
        }

        long getTimeDelta() {
            long startTime = LWJGL.glGetQueryObjectui64(this.startTime, GL32C.GL_QUERY_RESULT);
            long endTime = LWJGL.glGetQueryObjectui64(this.endTime, GL32C.GL_QUERY_RESULT);
            return endTime - startTime;
        }

        void delete() {
            releaseQuery(startTime);
            releaseQuery(endTime);
        }
    }

    private final ObjectArrayFIFOQueue<InFlightQuery> inFlightQueries = new ObjectArrayFIFOQueue<>();
    private int startQueryId = INVALID_ID;

    private static final IntArrayFIFOQueue QUERY_POOL = new IntArrayFIFOQueue();

    private long lastTime;

    private static int allocateQuery() {
        if (!QUERY_POOL.isEmpty()) {
            return QUERY_POOL.dequeueInt();
        } else {
            return LWJGL.glGenQueries();
        }
    }

    private static void releaseQuery(int id) {
        QUERY_POOL.enqueue(id);
    }

    public void startProfiling() {
        if (startQueryId != INVALID_ID) {
            throw new IllegalStateException("Query already started but not ended");
        }
        int id = allocateQuery();
        LWJGL.glQueryCounter(id, GL33C.GL_TIMESTAMP);
        startQueryId = id;
    }

    public void finishProfiling() {
        if (startQueryId == INVALID_ID) {
            throw new IllegalStateException("Trying to end query that hasn't started yet");
        }
        int id = allocateQuery();
        LWJGL.glQueryCounter(id, GL33C.GL_TIMESTAMP);
        inFlightQueries.enqueue(new InFlightQuery(startQueryId, id));
        startQueryId = -1;
    }

    public void updateTime() {
        if (inFlightQueries.size() < QUERY_FRAME_LAG_COUNT) {
            return;
        }
        TimerQueryManager.InFlightQuery query = inFlightQueries.dequeue();
        lastTime = query.getTimeDelta();
        query.delete();
    }

    @Override
    public void close() {
        while (!inFlightQueries.isEmpty()) {
            inFlightQueries.dequeue().delete();
        }
        if (startQueryId != -1) {
            releaseQuery(startQueryId);
            startQueryId = -1;
        }
    }

    // Obsidian Edition: written out from Lombok's @Getter/@Setter.
    public long getLastTime() {
        return this.lastTime;
    }
}
