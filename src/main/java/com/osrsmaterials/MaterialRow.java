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

import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.util.AsyncBufferedImage;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class MaterialRow extends JPanel
{
    private int currentQuantity;
    private final JLabel totalLabel = new JLabel();
    private final JLabel nameLabel = new JLabel();
    private final JLabel iconLabel = new JLabel();

    private final JPanel actionPanel = new JPanel(new CardLayout());
    private final JTextField inputField = new JTextField();

    private boolean isAddingMode = true;

    public MaterialRow(String name, AsyncBufferedImage itemImage, int initialQty)
    {
        this.currentQuantity = initialQty;

        setLayout(new BorderLayout(10, 0));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        setPreferredSize(new Dimension(0, 50));

        setBackground(ColorScheme.DARKER_GRAY_COLOR);
        setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, ColorScheme.DARK_GRAY_COLOR),
                new EmptyBorder(5, 5, 5, 5)
        ));

        JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftPanel.setOpaque(false); // Fixes ghosting background


        JCheckBox completedBox = new JCheckBox();
        completedBox.setBackground(ColorScheme.DARKER_GRAY_COLOR);
        completedBox.setOpaque(false); // Critical: transparent background
        completedBox.setFocusPainted(false); // No highlight box
        completedBox.setRolloverEnabled(false); // No hover effect
        completedBox.setBorder(new LineBorder(Color.GRAY, 1));
        completedBox.setBorderPainted(true);
        completedBox.addActionListener(e -> toggleCompletion(completedBox.isSelected()));

        itemImage.addTo(iconLabel);

        leftPanel.add(completedBox);
        leftPanel.add(iconLabel);

        add(leftPanel, BorderLayout.WEST);

        // --- CENTER: Name, Total, & Remove ---
        JPanel centerPanel = new JPanel(new GridBagLayout());
        centerPanel.setOpaque(false);

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.anchor = GridBagConstraints.WEST;

        nameLabel.setText(name);
        nameLabel.setFont(FontManager.getRunescapeSmallFont());
        nameLabel.setForeground(Color.WHITE);
        c.gridx = 0; c.gridy = 0;
        centerPanel.add(nameLabel, c);

        totalLabel.setFont(FontManager.getRunescapeSmallFont());
        totalLabel.setForeground(ColorScheme.GRAND_EXCHANGE_PRICE);
        updateTotalDisplay();
        c.gridx = 0; c.gridy = 1;
        centerPanel.add(totalLabel, c);

        JLabel removeLabel = new JLabel("Remove");
        removeLabel.setFont(FontManager.getRunescapeSmallFont());
        removeLabel.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
        removeLabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        removeLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                Container parent = getParent();
                parent.remove(MaterialRow.this);
                parent.revalidate();
                parent.repaint();
            }
            @Override
            public void mouseEntered(MouseEvent e) { removeLabel.setForeground(Color.RED); }
            @Override
            public void mouseExited(MouseEvent e) { removeLabel.setForeground(ColorScheme.LIGHT_GRAY_COLOR); }
        });


        c.gridx = 0; c.gridy = 2;
        centerPanel.add(removeLabel, c);
        add(centerPanel, BorderLayout.CENTER);

        actionPanel.setOpaque(false);

        JPanel buttonsPanel = new JPanel(new GridLayout(1, 2, 5, 0));
        buttonsPanel.setOpaque(false);

        JButton plusBtn = createSquareButton("+", true);
        JButton minusBtn = createSquareButton("-", false);

        buttonsPanel.add(plusBtn);
        buttonsPanel.add(minusBtn);

        JPanel inputPanel = new JPanel(new BorderLayout());
        inputPanel.setOpaque(false);

        inputField.setBackground(ColorScheme.DARK_GRAY_COLOR);
        inputField.setForeground(Color.WHITE);
        inputField.setCaretColor(Color.WHITE);
        inputField.setPreferredSize(new Dimension(50, 25));
        inputField.setBorder(BorderFactory.createLineBorder(ColorScheme.MEDIUM_GRAY_COLOR));
        inputField.setHorizontalAlignment(JTextField.CENTER);
        inputField.addActionListener(e -> commitInput());

        JButton cancelBtn = new JButton("x");
        cancelBtn.setPreferredSize(new Dimension(20, 20));
        cancelBtn.setMargin(new Insets(0,0,0,0));
        cancelBtn.setFocusPainted(false);
        cancelBtn.setBackground(ColorScheme.DARKER_GRAY_COLOR);
        cancelBtn.setForeground(Color.WHITE);
        cancelBtn.setBorder(null);
        cancelBtn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { cancelBtn.setForeground(Color.RED); }
            public void mouseExited(MouseEvent e) { cancelBtn.setForeground(Color.WHITE); }
        });
        cancelBtn.addActionListener(e -> {
            CardLayout cl = (CardLayout) actionPanel.getLayout();
            cl.show(actionPanel, "BUTTONS");
        });

        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(cancelBtn, BorderLayout.EAST);

        actionPanel.add(buttonsPanel, "BUTTONS");
        actionPanel.add(inputPanel, "INPUT");
        add(actionPanel, BorderLayout.EAST);
    }

    private JButton createSquareButton(String text, boolean isAdd)
    {
        JButton btn = new JButton(text);

        btn.setPreferredSize(new Dimension(25, 25));
        btn.setMaximumSize(new Dimension(25, 25));
        btn.setMinimumSize(new Dimension(25, 25));

        btn.setFont(FontManager.getRunescapeBoldFont());
        btn.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
        btn.setBackground(ColorScheme.DARK_GRAY_COLOR);
        btn.setBorder(BorderFactory.createLineBorder(ColorScheme.MEDIUM_GRAY_COLOR));
        btn.setFocusPainted(false);

        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btn.setBackground(ColorScheme.MEDIUM_GRAY_COLOR); }
            public void mouseExited(MouseEvent e) { btn.setBackground(ColorScheme.DARK_GRAY_COLOR); }
        });

        btn.addActionListener(e -> {
            isAddingMode = isAdd;
            CardLayout cl = (CardLayout) actionPanel.getLayout();
            cl.show(actionPanel, "INPUT");
            inputField.requestFocusInWindow();
        });

        return btn;
    }

    private void toggleCompletion(boolean completed)
    {
        Color targetColor = completed ? Color.GRAY : Color.WHITE;
        Color priceColor = completed ? Color.GRAY : ColorScheme.GRAND_EXCHANGE_PRICE;
        nameLabel.setForeground(targetColor);
        totalLabel.setForeground(priceColor);
    }

    private void commitInput()
    {
        try {
            int value = Integer.parseInt(inputField.getText());
            if (isAddingMode) currentQuantity += value;
            else currentQuantity -= value;
            updateTotalDisplay();
        } catch (NumberFormatException ignored) {}
        inputField.setText("");
        CardLayout cl = (CardLayout) actionPanel.getLayout();
        cl.show(actionPanel, "BUTTONS");
    }

    private void updateTotalDisplay()
    {
        totalLabel.setText("Total: " + currentQuantity);
    }
}