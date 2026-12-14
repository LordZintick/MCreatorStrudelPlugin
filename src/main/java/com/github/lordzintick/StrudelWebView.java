package com.github.lordzintick;

import net.mcreator.Launcher;
import net.mcreator.ui.chromium.CefUtils;
import net.mcreator.ui.chromium.SwingJSDialogHandler;
import net.mcreator.ui.chromium.osr.CefBrowserOsrCustom;
import net.mcreator.ui.chromium.osr.JBCefOsrComponent;
import net.mcreator.ui.chromium.osr.JBCefOsrHandler;
import org.cef.CefClient;
import org.cef.OS;
import org.cef.browser.CefBrowser;
import org.cef.browser.CefFrame;
import org.cef.browser.CefRendering;
import org.cef.handler.CefFocusHandlerAdapter;
import org.cef.handler.CefKeyboardHandlerAdapter;
import org.cef.handler.CefRequestHandlerAdapter;
import org.cef.network.CefRequest;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.Closeable;
import java.lang.reflect.Method;

public class StrudelWebView extends JPanel implements Closeable {

    private final CefClient client;
    private final CefBrowser browser;
    private final Component cefComponent;

    public StrudelWebView(String url) {
        super(new BorderLayout());
        this.client = CefUtils.createClient();

        this.client.addJSDialogHandler(new SwingJSDialogHandler(this));

        this.client.addRequestHandler(new CefRequestHandlerAdapter() {
            @Override
            public boolean onBeforeBrowse(CefBrowser browser, CefFrame frame, CefRequest request,
                                          boolean userGesture, boolean isRedirect) {
                return !request.getURL().startsWith("http://localhost:");
            }
        });

        this.client.addKeyboardHandler(new CefKeyboardHandlerAdapter() {
            @Override
            public boolean onKeyEvent(CefBrowser browser, CefKeyEvent cefKeyEvent) {
                if (cefKeyEvent.windows_key_code == 123 && Launcher.version.isDevelopment()
                        && cefKeyEvent.type == CefKeyEvent.EventType.KEYEVENT_KEYUP) {
                    try {
                        Method m = browser.getClass().getMethod("openDevTools");
                        m.setAccessible(true);
                        m.invoke(browser);
                    } catch (Exception ignored) {}
                    return true;
                }
                return false;
            }
        });

        this.client.addFocusHandler(new CefFocusHandlerAdapter() {
            @Override
            public boolean onSetFocus(CefBrowser browser, FocusSource source) {
                if (!CefUtils.useOSR()) {
                    SwingUtilities.invokeLater(() -> {
                        if (!browser.getUIComponent().hasFocus()) {
                            if (OS.isLinux()) browser.getUIComponent().requestFocus();
                            else browser.getUIComponent().requestFocusInWindow();
                        }
                    });
                }
                return false;
            }
        });

        if (CefUtils.useOSR()) {
            JBCefOsrComponent osrComponent = new JBCefOsrComponent();
            JBCefOsrHandler handler = new JBCefOsrHandler(osrComponent);
            osrComponent.setRenderHandler(handler);
            this.browser = new CefBrowserOsrCustom(this.client, url,
                    new CefRendering.CefRenderingWithHandler(handler, osrComponent), false);
            osrComponent.setBrowser(this.browser);
        } else {
            this.browser = this.client.createBrowser(url, CefRendering.DEFAULT, false);
        }

        this.cefComponent = browser.getUIComponent();
        this.cefComponent.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                browser.setFocus(true);
                cefComponent.requestFocusInWindow();
            }
        });

        add(cefComponent, BorderLayout.CENTER);
    }

    @Override
    public void close() {
        remove(cefComponent);
        browser.setCloseAllowed();
        browser.close(true);
        client.dispose();
    }
}