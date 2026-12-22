package ru.vsu.cg.chuprikov.functionplotter.rasterization;

@FunctionalInterface
public interface PixelDrawer {
    void drawPixel(int x, int y);
}