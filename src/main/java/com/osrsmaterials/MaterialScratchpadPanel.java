/*
 * Copyright (c) 2025, [Ricky/Derpsheep]
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 * list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 * this list of conditions and the following disclaimer in the documentation
 * and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.osrsmaterials;

import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.AsyncBufferedImage;
import net.runelite.http.api.item.ItemPrice;

import javax.inject.Inject;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

public class MaterialScratchpadPanel extends PluginPanel
{
    private final ItemManager itemManager;
    private final JTextField searchInput;

    // Pause Logic setup
    private final Timer searchTimer;

    private final JPanel centerCardPanel = new JPanel(new CardLayout());
    private final JPanel savedListContainer = new JPanel();
    private final JPanel suggestionListContainer = new JPanel();

    @Inject
    public MaterialScratchpadPanel(ItemManager itemManager)
    {
        super(false);
        this.itemManager = itemManager;

        // Debouncer
        searchTimer = new Timer(500, e -> performSearch());
        searchTimer.setRepeats(false);

        setLayout(new BorderLayout());
        setBackground(ColorScheme.DARK_GRAY_COLOR);

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
        topPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);

        JPanel searchContainer = new JPanel(new BorderLayout());
        searchContainer.setBackground(ColorScheme.DARKER_GRAY_COLOR);
        searchContainer.setBorder(new EmptyBorder(5, 8, 5, 8));

        // SEARCH INPUT with Ghost Text and Timer Logic
        searchInput = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty() && !isFocusOwner()) {
                    g.setColor(Color.GRAY);
                    Graphics2D g2 = (Graphics2D) g;
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g.drawString("Search item...", 0, (getHeight() / 2) + 4);
                }
            }
        };
        searchInput.setBorder(null);
        searchInput.setBackground(ColorScheme.DARKER_GRAY_COLOR);
        searchInput.setForeground(Color.WHITE);
        searchInput.setCaretColor(Color.WHITE);

        // Restarts the timer whenever you type
        searchInput.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { onTyping(); }
            public void removeUpdate(DocumentEvent e) { onTyping(); }
            public void changedUpdate(DocumentEvent e) { onTyping(); }
        });

        // CLEAR SEARCH BUTTON
        JButton clearSearchBtn = new JButton("X");
        clearSearchBtn.setPreferredSize(new Dimension(20, 20));
        clearSearchBtn.setFont(FontManager.getRunescapeBoldFont());
        clearSearchBtn.setForeground(Color.RED);
        clearSearchBtn.setBackground(ColorScheme.DARKER_GRAY_COLOR);
        clearSearchBtn.setBorder(null);
        clearSearchBtn.setFocusPainted(false);
        clearSearchBtn.setContentAreaFilled(false);
        clearSearchBtn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { clearSearchBtn.setForeground(Color.WHITE); }
            public void mouseExited(MouseEvent e) { clearSearchBtn.setForeground(Color.RED); }
        });
        clearSearchBtn.addActionListener(e -> cancelSearch());

        searchContainer.add(searchInput, BorderLayout.CENTER);
        searchContainer.add(clearSearchBtn, BorderLayout.EAST);

        // CLEAR LIST BUTTON (Bottom of top panel)
        JButton clearListBtn = new JButton("Clear Entire List");
        clearListBtn.setFont(FontManager.getRunescapeSmallFont());
        clearListBtn.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
        clearListBtn.setBackground(ColorScheme.DARK_GRAY_COLOR);
        clearListBtn.setBorder(new EmptyBorder(5, 0, 0, 0));
        clearListBtn.setFocusPainted(false);
        clearListBtn.setContentAreaFilled(false);
        clearListBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        clearListBtn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { clearListBtn.setForeground(Color.RED); }
            public void mouseExited(MouseEvent e) { clearListBtn.setForeground(ColorScheme.LIGHT_GRAY_COLOR); }
        });
        clearListBtn.addActionListener(e -> {
            if (savedListContainer.getComponentCount() > 0) {
                int confirm = JOptionPane.showConfirmDialog(this, "Delete all items?", "Clear List", JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    savedListContainer.removeAll();
                    savedListContainer.revalidate();
                    savedListContainer.repaint();
                }
            }
        });

        topPanel.add(searchContainer, BorderLayout.CENTER);
        topPanel.add(clearListBtn, BorderLayout.SOUTH);
        add(topPanel, BorderLayout.NORTH);

        centerCardPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);

        // Saved shopping list
        savedListContainer.setLayout(new BoxLayout(savedListContainer, BoxLayout.Y_AXIS));
        savedListContainer.setBackground(ColorScheme.DARK_GRAY_COLOR);

        suggestionListContainer.setLayout(new BoxLayout(suggestionListContainer, BoxLayout.Y_AXIS));
        suggestionListContainer.setBackground(ColorScheme.DARK_GRAY_COLOR);

        // Scroll Wrapper
        JScrollPane scrollPane = new JScrollPane(centerCardPanel);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setBackground(ColorScheme.DARK_GRAY_COLOR);
        scrollPane.getVerticalScrollBar().setPreferredSize(new Dimension(12, 0));
        scrollPane.getVerticalScrollBar().setBorder(new EmptyBorder(0, 0, 0, 0));

        centerCardPanel.add(savedListContainer, "SAVED");
        centerCardPanel.add(suggestionListContainer, "SUGGESTIONS");

        add(scrollPane, BorderLayout.CENTER);
    }

    // --- LOGIC ---

    private void onTyping()
    {
        // 1. If empty, show saved list immediately
        if (searchInput.getText().isEmpty()) {
            searchTimer.stop();
            showView("SAVED");
            return;
        }

        // 2. If typing, switch to suggestions (it will be empty briefly) and reset timer
        showView("SUGGESTIONS");
        searchTimer.restart(); // This resets the 0.5s clock
    }

    private void performSearch()
    {
        String query = searchInput.getText();
        if (query.isEmpty()) return;

        suggestionListContainer.removeAll();

        // should technically be async(allegedly). For now, this is fast enough.
        List<ItemPrice> results = itemManager.search(query);

        if (results.isEmpty()) {
            JLabel noRes = new JLabel("No results found.");
            noRes.setForeground(Color.GRAY);
            noRes.setBorder(new EmptyBorder(10, 10, 10, 10));
            suggestionListContainer.add(noRes);
        } else {
            // results limit
            results.stream().limit(15).forEach(item -> {
                JPanel row = createSuggestionRow(item);
                suggestionListContainer.add(row);
            });
        }

        suggestionListContainer.revalidate();
        suggestionListContainer.repaint();
    }

    private void showView(String cardName)
    {
        CardLayout cl = (CardLayout) centerCardPanel.getLayout();
        cl.show(centerCardPanel, cardName);
    }

    private void cancelSearch()
    {
        searchTimer.stop();
        searchInput.setText("");
        showView("SAVED");
        searchInput.requestFocusInWindow();
    }

    private JPanel createSuggestionRow(ItemPrice item)
    {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40)); // Fixed height rows
        row.setBorder(new EmptyBorder(5, 5, 5, 5));

        JLabel iconLabel = new JLabel();
        AsyncBufferedImage icon = itemManager.getImage(item.getId());
        icon.addTo(iconLabel);

        JLabel nameLabel = new JLabel(item.getName());
        nameLabel.setForeground(Color.WHITE);
        nameLabel.setFont(FontManager.getRunescapeSmallFont());

        row.add(iconLabel, BorderLayout.WEST);
        row.add(nameLabel, BorderLayout.CENTER);

        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                row.setBackground(ColorScheme.DARK_GRAY_HOVER_COLOR);
                row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
                row.setCursor(Cursor.getDefaultCursor());
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                // Item Selected: Add it and clear search
                askForInitialValue(item);
            }
        });

        return row;
    }

    private void askForInitialValue(ItemPrice item)
    {
        // Clear search UI first
        cancelSearch();

        String input = JOptionPane.showInputDialog(this,
                "Enter initial quantity for " + item.getName(), "0");

        if (input != null && !input.isEmpty())
        {
            try {
                int qty = Integer.parseInt(input);
                addMaterialRow(item, qty);
            } catch (NumberFormatException e) { }
        }
    }

    private void addMaterialRow(ItemPrice item, int qty)
    {
        AsyncBufferedImage icon = itemManager.getImage(item.getId());
        MaterialRow row = new MaterialRow(item.getName(), icon, qty);

        savedListContainer.add(row);
        savedListContainer.revalidate();
        savedListContainer.repaint();
    }
}