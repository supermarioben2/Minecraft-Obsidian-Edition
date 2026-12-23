package org.embeddedt.embeddium.impl.render.chunk.compile.executor;

import java.util.Objects;

public interface ChunkJobResult<OUTPUT> { // Obsidian Edition: sealed (Success or Failure) in Celeritas; Java 8 has no sealed types
    // Obsidian Edition: a record in Celeritas, written as a Java 8 class.
    static final class Success<OUTPUT> implements ChunkJobResult<OUTPUT> {
        private final OUTPUT output;
        private final long executionTimeNanos;

        public Success(OUTPUT output, long executionTimeNanos) {
            this.output = output;
            this.executionTimeNanos = executionTimeNanos;
        }

        public OUTPUT output() {
            return this.output;
        }

        public long executionTimeNanos() {
            return this.executionTimeNanos;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Success)) return false;
            Success<?> other = (Success<?>) o;
            return java.util.Objects.equals(this.output, other.output) && this.executionTimeNanos == other.executionTimeNanos;
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(this.output, this.executionTimeNanos);
        }

        @Override
        public String toString() {
            return "Success[" + "output=" + this.output + ", " + "executionTimeNanos=" + this.executionTimeNanos + "]";
        }
    }

    // Obsidian Edition: a record in Celeritas, written as a Java 8 class.
    static final class Failure<OUTPUT> implements ChunkJobResult<OUTPUT> {
        private final Throwable throwable;

        public Failure(Throwable throwable) {
            Objects.requireNonNull(throwable);
            this.throwable = throwable;
        }

        public Throwable throwable() {
            return this.throwable;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Failure)) return false;
            Failure<?> other = (Failure<?>) o;
            return java.util.Objects.equals(this.throwable, other.throwable);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(this.throwable);
        }

        @Override
        public String toString() {
            return "Failure[" + "throwable=" + this.throwable + "]";
        }



        public void abort() {
            if (this.throwable instanceof RuntimeException) {
                RuntimeException crashException = (RuntimeException) this.throwable;
                // Propagate RuntimeExceptions directly to provide extra information if they are a vanilla crash exception
                throw crashException;
            } else {
                throw new RuntimeException("Exception thrown while executing job", this.throwable);
            }
        }
    }
}
