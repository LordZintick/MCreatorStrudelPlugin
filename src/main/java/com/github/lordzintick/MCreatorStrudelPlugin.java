package com.github.lordzintick;

import net.mcreator.plugin.JavaPlugin;
import net.mcreator.plugin.Plugin;
import net.mcreator.plugin.events.workspace.MCreatorLoadedEvent;
import net.mcreator.ui.MCreator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.swing.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class MCreatorStrudelPlugin extends JavaPlugin {
    public static final Logger LOG = LogManager.getLogger("MCreator Strudel");

    public MCreatorStrudelPlugin(Plugin plugin) {
        super(plugin);

        addListener(MCreatorLoadedEvent.class, event ->
                SwingUtilities.invokeLater(() -> addStrudelTab(event.getMCreator())));
    }

    private void addStrudelTab(MCreator mcreator) {
        StrudelStudioPanel panel = new StrudelStudioPanel(mcreator.getWorkspacePanel());

        mcreator.getWorkspacePanel().addVerticalTab(
                "Strudel", panel
        );

        mcreator.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                panel.disposeResources();
            }
        });
    }
}
