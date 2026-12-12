package com.uprfvx.compat;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Compares the Swing stand-ins with real Swing (available on the desktop JVM running these tests):
 * the same actions on check boxes, radio buttons in a group, combo boxes, sliders and spinners must
 * give the same states and fire the same events in the same order, since the desktop window's logic
 * runs on them in the app.
 */
class SwingCompatibilityTest {

    static {
        System.setProperty("java.awt.headless", "true");
    }

    @Test
    void buttonsAndGroupsBehaveLikeSwing() {
        Random rnd = new Random(11);
        for (int round = 0; round < 30; round++) {
            List<String> real = new ArrayList<>();
            List<String> ours = new ArrayList<>();
            javax.swing.AbstractButton[] r = new javax.swing.AbstractButton[5];
            com.uprfvx.compat.swing.AbstractButton[] o = new com.uprfvx.compat.swing.AbstractButton[5];
            javax.swing.ButtonGroup rg = new javax.swing.ButtonGroup();
            com.uprfvx.compat.swing.ButtonGroup og = new com.uprfvx.compat.swing.ButtonGroup();
            for (int i = 0; i < 5; i++) {
                boolean radio = i < 3;
                r[i] = radio ? new javax.swing.JRadioButton("b" + i) : new javax.swing.JCheckBox("b" + i);
                o[i] = radio ? new com.uprfvx.compat.swing.JRadioButton("b" + i) : new com.uprfvx.compat.swing.JCheckBox("b" + i);
                int n = i;
                r[i].addActionListener(e -> real.add("action" + n));
                r[i].addItemListener(e -> real.add("item" + n + ":" + e.getStateChange()));
                o[i].addActionListener(e -> ours.add("action" + n));
                o[i].addItemListener(e -> ours.add("item" + n + ":" + e.getStateChange()));
                if (radio) {
                    rg.add(r[i]);
                    og.add(o[i]);
                }
            }
            for (int step = 0; step < 40; step++) {
                int i = rnd.nextInt(5);
                switch (rnd.nextInt(5)) {
                    case 0:
                        r[i].doClick(0);
                        o[i].doClick(0);
                        break;
                    case 1:
                    case 2: {
                        boolean b = rnd.nextBoolean();
                        r[i].setSelected(b);
                        o[i].setSelected(b);
                        break;
                    }
                    case 3: {
                        boolean b = rnd.nextBoolean();
                        r[i].setEnabled(b);
                        o[i].setEnabled(b);
                        break;
                    }
                    default:
                        rg.clearSelection();
                        og.clearSelection();
                        break;
                }
                for (int k = 0; k < 5; k++) {
                    assertEquals(r[k].isSelected(), o[k].isSelected(), "round " + round + " step " + step + " button " + k);
                }
            }
            assertEquals(real, ours, "events in round " + round);
        }
    }

    @Test
    void comboBoxesBehaveLikeSwing() {
        List<String> real = new ArrayList<>();
        List<String> ours = new ArrayList<>();
        javax.swing.JComboBox<String> r = new javax.swing.JComboBox<>();
        com.uprfvx.compat.swing.JComboBox<String> o = new com.uprfvx.compat.swing.JComboBox<>();
        r.addActionListener(e -> real.add("action:" + r.getSelectedIndex()));
        r.addItemListener(e -> real.add("item:" + e.getItem() + ":" + e.getStateChange()));
        o.addActionListener(e -> ours.add("action:" + o.getSelectedIndex()));
        o.addItemListener(e -> ours.add("item:" + e.getItem() + ":" + e.getStateChange()));

        r.setModel(new javax.swing.DefaultComboBoxModel<>(new String[]{"a", "b", "c"}));
        o.setModel(new com.uprfvx.compat.swing.DefaultComboBoxModel<>(new String[]{"a", "b", "c"}));
        for (int i : new int[]{2, 2, 0, 1, -1, 1}) {
            r.setSelectedIndex(i);
            o.setSelectedIndex(i);
            assertEquals(r.getSelectedIndex(), o.getSelectedIndex());
        }
        r.removeAllItems();
        o.removeAllItems();
        r.addItem("x");
        o.addItem("x");
        r.addItem("y");
        o.addItem("y");
        r.setSelectedItem("y");
        o.setSelectedItem("y");
        r.setSelectedItem("not there");
        o.setSelectedItem("not there");
        assertEquals(r.getSelectedIndex(), o.getSelectedIndex());
        assertEquals(real, ours);
    }

    @Test
    void slidersAndSpinnersBehaveLikeSwing() {
        List<String> real = new ArrayList<>();
        List<String> ours = new ArrayList<>();
        javax.swing.JSlider rs = new javax.swing.JSlider();
        com.uprfvx.compat.swing.JSlider os = new com.uprfvx.compat.swing.JSlider();
        rs.addChangeListener(e -> real.add("slider:" + rs.getValue()));
        os.addChangeListener(e -> ours.add("slider:" + os.getValue()));
        for (int v : new int[]{10, 10, 200, -5, 50}) {
            rs.setValue(v);
            os.setValue(v);
        }
        rs.setMinimum(20);
        os.setMinimum(20);
        rs.setMaximum(30);
        os.setMaximum(30);
        assertEquals(rs.getValue(), os.getValue());

        javax.swing.JSpinner rp = new javax.swing.JSpinner(new javax.swing.SpinnerNumberModel(1, 1, 5, 1));
        com.uprfvx.compat.swing.JSpinner op = new com.uprfvx.compat.swing.JSpinner(
                new com.uprfvx.compat.swing.SpinnerNumberModel(1, 1, 5, 1));
        rp.addChangeListener(e -> real.add("spinner:" + rp.getValue()));
        op.addChangeListener(e -> ours.add("spinner:" + op.getValue()));
        for (int i = 0; i < 7; i++) {
            Object rn = rp.getNextValue();
            Object on = op.getNextValue();
            assertEquals(rn, on);
            if (rn != null) {
                rp.setValue(rn);
                op.setValue(on);
            }
        }
        assertEquals(rp.getPreviousValue(), op.getPreviousValue());
        assertEquals(real, ours);
    }
}
