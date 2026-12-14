package com.github.lordzintick;

import net.mcreator.ui.chromium.RequestHandler;
import net.mcreator.ui.chromium.WebView;
import net.mcreator.ui.workspace.AbstractMainWorkspacePanel;
import net.mcreator.ui.workspace.AbstractWorkspacePanel;

import java.awt.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class StrudelStudioPanel extends AbstractWorkspacePanel {
    private StrudelWebView webView;
    private StrudelAudioBridge audioBridge;
    private final AtomicBoolean disposed = new AtomicBoolean(false);

    public StrudelStudioPanel(AbstractMainWorkspacePanel workspacePanel) {
        super(workspacePanel);
        setLayout(new BorderLayout());

        audioBridge = new StrudelAudioBridge(workspacePanel.getMCreator().getWorkspace());
        webView = new StrudelWebView(audioBridge.getUrl());

        add(webView, BorderLayout.CENTER);
    }

    public void disposeResources() {
        if (disposed.compareAndSet(false, true)) {
            webView.close();
            audioBridge.close();
        }
    }

    @Override
    public void reloadElements() {}

    @Override
    public void refilterElements() {}
}
