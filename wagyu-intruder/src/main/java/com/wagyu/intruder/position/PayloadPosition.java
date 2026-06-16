package com.wagyu.intruder.position;

import java.util.Objects;

public class PayloadPosition {
    private int startIndex;
    private int endIndex;
    private String marker;
    private int payloadSetIndex;

    public PayloadPosition() {
    }

    public PayloadPosition(int startIndex, int endIndex, String marker, int payloadSetIndex) {
        this.startIndex = startIndex;
        this.endIndex = endIndex;
        this.marker = marker;
        this.payloadSetIndex = payloadSetIndex;
    }

    public PayloadPosition(int startIndex, int endIndex) {
        this.startIndex = startIndex;
        this.endIndex = endIndex;
    }

    public static PayloadPositionBuilder builder() {
        return new PayloadPositionBuilder();
    }

    public int getStartIndex() {
        return startIndex;
    }

    public void setStartIndex(int startIndex) {
        this.startIndex = startIndex;
    }

    public int getEndIndex() {
        return endIndex;
    }

    public void setEndIndex(int endIndex) {
        this.endIndex = endIndex;
    }

    public String getMarker() {
        return marker;
    }

    public void setMarker(String marker) {
        this.marker = marker;
    }

    public int getPayloadSetIndex() {
        return payloadSetIndex;
    }

    public void setPayloadSetIndex(int payloadSetIndex) {
        this.payloadSetIndex = payloadSetIndex;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PayloadPosition that = (PayloadPosition) o;
        return startIndex == that.startIndex && endIndex == that.endIndex;
    }

    @Override
    public int hashCode() {
        return Objects.hash(startIndex, endIndex);
    }

    @Override
    public String toString() {
        return "PayloadPosition{startIndex=" + startIndex + ", endIndex=" + endIndex +
                ", marker='" + marker + "', payloadSetIndex=" + payloadSetIndex + "}";
    }

    public static class PayloadPositionBuilder {
        private int startIndex;
        private int endIndex;
        private String marker;
        private int payloadSetIndex;

        PayloadPositionBuilder() {
        }

        public PayloadPositionBuilder startIndex(int startIndex) {
            this.startIndex = startIndex;
            return this;
        }

        public PayloadPositionBuilder endIndex(int endIndex) {
            this.endIndex = endIndex;
            return this;
        }

        public PayloadPositionBuilder marker(String marker) {
            this.marker = marker;
            return this;
        }

        public PayloadPositionBuilder payloadSetIndex(int payloadSetIndex) {
            this.payloadSetIndex = payloadSetIndex;
            return this;
        }

        public PayloadPosition build() {
            return new PayloadPosition(startIndex, endIndex, marker, payloadSetIndex);
        }
    }
}
