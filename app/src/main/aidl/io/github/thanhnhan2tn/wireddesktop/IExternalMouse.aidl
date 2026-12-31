package io.github.thanhnhan2tn.wireddesktop;

interface IExternalMouse {
    boolean rightClick(int displayId, float x, float y) = 0;
    boolean scroll(int displayId, float x, float y, float horizontal, float vertical) = 1;
    boolean isReady() = 2;
    void destroy() = 16777114;
}
