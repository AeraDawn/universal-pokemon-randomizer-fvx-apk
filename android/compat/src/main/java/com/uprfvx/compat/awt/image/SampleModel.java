package com.uprfvx.compat.awt.image;

import java.util.Arrays;

/**
 * Stand-in for {@code java.awt.image.SampleModel}: only describes how many bits each band has.
 */
public class SampleModel {

    private final int width;
    private final int height;
    private final int transferType;
    private final int[] sampleSizes;

    SampleModel(int width, int height, int transferType, int[] sampleSizes) {
        this.width = width;
        this.height = height;
        this.transferType = transferType;
        this.sampleSizes = sampleSizes.clone();
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getNumBands() {
        return sampleSizes.length;
    }

    public int getTransferType() {
        return transferType;
    }

    public int getDataType() {
        return transferType;
    }

    public int getSampleSize(int band) {
        return sampleSizes[band];
    }

    public int[] getSampleSize() {
        return sampleSizes.clone();
    }

    @Override
    public String toString() {
        return "SampleModel[" + width + "x" + height + ", bits=" + Arrays.toString(sampleSizes) + "]";
    }
}
