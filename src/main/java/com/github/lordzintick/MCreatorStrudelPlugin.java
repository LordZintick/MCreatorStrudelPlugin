package com.github.lordzintick;

import net.mcreator.plugin.JavaPlugin;
import net.mcreator.plugin.Plugin;
import net.mcreator.plugin.events.workspace.MCreatorLoadedEvent;
import net.mcreator.ui.MCreator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.cef.CefApp;
import org.cef.callback.CefCommandLine;
import org.cef.handler.CefAppHandlerAdapter;

import javax.swing.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class MCreatorStrudelPlugin extends JavaPlugin {
    public static final Logger LOG = LogManager.getLogger("MCreator Music REPL");

    public MCreatorStrudelPlugin(Plugin plugin) {
        super(plugin);

        addListener(MCreatorLoadedEvent.class, event ->
                SwingUtilities.invokeLater(() -> addStrudelTab(event.getMCreator())));

        CefApp.addAppHandler(new CefAppHandlerAdapter(null) {
            @Override
            public void onBeforeCommandLineProcessing(String process_type, CefCommandLine command_line) {
                command_line.appendSwitchWithValue("audio-buffer-size", "4096");
            }
        });
    }

    private void addStrudelTab(MCreator mcreator) {
        StrudelStudioPanel panel = new StrudelStudioPanel(mcreator.getWorkspacePanel());

        mcreator.getWorkspacePanel().addVerticalTab(
                "Music REPL", panel
        );

        mcreator.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                panel.disposeResources();
            }
        });
    }
}
