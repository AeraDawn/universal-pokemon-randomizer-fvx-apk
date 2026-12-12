package com.uprfvx.compat.swing;

import com.uprfvx.compat.awt.Color;
import com.uprfvx.compat.awt.Component;
import com.uprfvx.compat.awt.Container;
import com.uprfvx.compat.awt.Dimension;
import com.uprfvx.compat.awt.Font;
import com.uprfvx.compat.awt.Insets;
import com.uprfvx.compat.swing.border.EmptyBorder;
import com.uprfvx.compat.swing.border.TitledBorder;

import org.w3c.dom.Element;
import org.w3c.dom.Node;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;

import javax.xml.parsers.DocumentBuilderFactory;

/**
 * Builds the controls of a class designed with IntelliJ's GUI designer from its .form file, and
 * assigns them to the class's bound fields. On the desktop, IntelliJ's build step generates this
 * code ("$$$setupUI$$$") into the class; here the build adds a call to {@link #setupUI} instead.
 * <br>
 * Children are kept in the form's grid order (row, then column), which the Android app uses to
 * lay them out. Spacers are skipped. Button groups are created as in the form.
 */
public final class FormLoader {

    private FormLoader() {
    }

    /** Builds the form of the target's class. Returns a marker object (it is assigned to a field). */
    public static Object setupUI(Object target) {
        Class<?> cls = target.getClass();
        // the form belongs to the class that declares the call, which may be a superclass of target's class
        while (cls != null && cls.getResource(cls.getSimpleName() + ".form") == null) {
            cls = cls.getSuperclass();
        }
        if (cls == null) {
            throw new IllegalStateException("No .form file for " + target.getClass().getName());
        }
        String resource = "/" + cls.getName().replace('.', '/') + ".form";
        try (InputStream in = cls.getResourceAsStream(resource)) {
            Element root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(in).getDocumentElement();
            new FormLoader.Builder(target, cls).buildForm(root);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Could not load " + resource, e);
        }
        return Boolean.TRUE;
    }

    /** Reads the root element of a form file, to find the class it is bound to and its root binding. */
    private static Element readForm(String formFile) throws Exception {
        String resource = "/" + formFile;
        try (InputStream in = FormLoader.class.getResourceAsStream(resource)) {
            if (in == null) throw new IllegalStateException("Missing form " + formFile);
            return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(in).getDocumentElement();
        }
    }

    private static final class Builder {
        private final Object target;
        private final Class<?> formClass;
        private final Map<String, Component> byId = new HashMap<>();

        Builder(Object target, Class<?> formClass) {
            this.target = target;
            this.formClass = formClass;
        }

        void buildForm(Element form) throws Exception {
            for (Element e : children(form)) {
                if (isComponentElement(e)) {
                    build(e);
                } else if (e.getTagName().equals("buttonGroups")) {
                    buildButtonGroups(e);
                }
            }
        }

        private boolean isComponentElement(Element e) {
            switch (e.getTagName()) {
                case "grid":
                case "component":
                case "scrollpane":
                case "tabbedpane":
                case "nested-form":
                    return true;
                default:
                    return false;
            }
        }

        private Component build(Element e) throws Exception {
            Component c;
            switch (e.getTagName()) {
                case "grid":
                    c = new JPanel();
                    applyBorder((JComponent) c, child(e, "border"));
                    applyProperties(c, child(e, "properties"));
                    addChildren((Container) c, e);
                    break;
                case "scrollpane":
                    c = new JScrollPane();
                    applyProperties(c, child(e, "properties"));
                    addChildren((Container) c, e);
                    break;
                case "tabbedpane":
                    c = new JTabbedPane();
                    applyProperties(c, child(e, "properties"));
                    Element kids = child(e, "children");
                    if (kids != null) {
                        for (Element k : children(kids)) {
                            if (!isComponentElement(k)) continue;
                            Component tab = build(k);
                            Element tabInfo = child(child(k, "constraints"), "tabbedpane");
                            String title = tabInfo == null ? "" : text(tabInfo, "title", "title-resource-bundle", "title-key");
                            ((JTabbedPane) c).addTab(title, tab);
                        }
                    }
                    break;
                case "nested-form":
                    c = buildNestedForm(e);
                    break;
                default:
                    c = newComponent(e.getAttribute("class"));
                    applyProperties(c, child(e, "properties"));
                    break;
            }
            String id = e.getAttribute("id");
            if (!id.isEmpty()) byId.put(id, c);
            if (!e.getTagName().equals("nested-form")) bind(e.getAttribute("binding"), c);
            return c;
        }

        private Component buildNestedForm(Element e) throws Exception {
            Element nested = readForm(e.getAttribute("form-file"));
            Class<?> nestedClass = Class.forName(nested.getAttribute("bind-to-class"));
            Object instance = nestedClass.getDeclaredConstructor().newInstance();
            bind(e.getAttribute("binding"), instance);
            // the nested form's root component is in the field its root element is bound to
            for (Element r : children(nested)) {
                if (isComponentElement(r) && !r.getAttribute("binding").isEmpty()) {
                    Field f = findField(nestedClass, r.getAttribute("binding"));
                    if (f != null) {
                        f.setAccessible(true);
                        Object root = f.get(instance);
                        if (root instanceof Component) return (Component) root;
                    }
                }
            }
            return new JPanel();
        }

        private void addChildren(Container parent, Element e) throws Exception {
            Element kids = child(e, "children");
            if (kids == null) return;
            List<Element> ordered = new ArrayList<>();
            for (Element k : children(kids)) {
                if (isComponentElement(k)) ordered.add(k);
            }
            // keep the form's visual order: by grid row, then column
            ordered.sort((a, b) -> {
                int[] pa = gridPosition(a), pb = gridPosition(b);
                return pa[0] != pb[0] ? Integer.compare(pa[0], pb[0]) : Integer.compare(pa[1], pb[1]);
            });
            for (Element k : ordered) {
                parent.add(build(k));
            }
        }

        private int[] gridPosition(Element e) {
            Element grid = child(child(e, "constraints"), "grid");
            if (grid == null) return new int[]{0, 0};
            return new int[]{intAttr(grid, "row"), intAttr(grid, "column")};
        }

        private Component newComponent(String className) throws Exception {
            String name = className;
            if (name.startsWith("javax.swing.")) {
                name = "com.uprfvx.compat.swing." + name.substring("javax.swing.".length());
            } else if (name.startsWith("java.awt.")) {
                name = "com.uprfvx.compat.awt." + name.substring("java.awt.".length());
            }
            return (Component) Class.forName(name).getDeclaredConstructor().newInstance();
        }

        private void bind(String binding, Object value) throws Exception {
            if (binding == null || binding.isEmpty()) return;
            Field f = findField(formClass, binding);
            if (f == null) return;
            if (!f.getType().isInstance(value)) return;
            f.setAccessible(true);
            f.set(target, value);
        }

        private void applyBorder(JComponent c, Element border) {
            if (border == null) return;
            String title = text(border, "title", "title-resource-bundle", "title-key");
            if (title != null && !title.isEmpty()) {
                TitledBorder tb = new TitledBorder(title);
                Element font = child(border, "font");
                if (font != null && !font.getAttribute("style").isEmpty()) {
                    tb.setTitleFont(new Font("Dialog", intAttr(font, "style"), 12));
                }
                c.setBorder(tb);
            } else if (!"none".equals(border.getAttribute("type"))) {
                c.setBorder(new EmptyBorder(0, 0, 0, 0));
            }
        }

        private void applyProperties(Component c, Element props) throws Exception {
            if (props == null) return;
            for (Element p : children(props)) {
                String name = p.getTagName();
                switch (name) {
                    case "text":
                    case "toolTipText":
                    case "title":
                    case "label": {
                        String s = text(p, "value", "resource-bundle", "key");
                        if (s != null) invoke(c, "set" + capitalize(name), String.class, s);
                        break;
                    }
                    case "model":
                        if (c instanceof JComboBox) {
                            DefaultComboBoxModel<Object> model = new DefaultComboBoxModel<>();
                            for (Element item : children(p)) model.addElement(item.getAttribute("value"));
                            @SuppressWarnings("unchecked")
                            JComboBox<Object> combo = (JComboBox<Object>) c;
                            combo.setModel(model);
                        }
                        break;
                    case "font":
                        if (!p.getAttribute("style").isEmpty()) {
                            c.setFont(new Font("Dialog", intAttr(p, "style"), 12));
                        }
                        break;
                    case "margin":
                        invoke(c, "setMargin", Insets.class, new Insets(intAttr(p, "top"), intAttr(p, "left"),
                                intAttr(p, "bottom"), intAttr(p, "right")));
                        break;
                    case "minimumSize":
                    case "preferredSize":
                    case "maximumSize":
                        invoke(c, "set" + capitalize(name), Dimension.class,
                                new Dimension(intAttr(p, "width"), intAttr(p, "height")));
                        break;
                    case "background":
                    case "foreground":
                        if (!p.getAttribute("color").isEmpty()) {
                            invoke(c, "set" + capitalize(name), Color.class, new Color(intAttr(p, "color"), true));
                        }
                        break;
                    case "labelFor":
                    case "icon":
                        // references to other components / images: not needed here
                        break;
                    default:
                        if (p.hasAttribute("value")) setSimpleProperty(c, name, p.getAttribute("value"));
                        break;
                }
            }
        }

        /** Sets a boolean, int, float or String property through its setter, if there is one. */
        private void setSimpleProperty(Object c, String name, String value) {
            String setter = "set" + capitalize(name);
            for (Method m : c.getClass().getMethods()) {
                if (!m.getName().equals(setter) || m.getParameterCount() != 1) continue;
                Class<?> t = m.getParameterTypes()[0];
                try {
                    if (t == boolean.class) {
                        m.invoke(c, Boolean.parseBoolean(value));
                    } else if (t == int.class) {
                        m.invoke(c, Integer.parseInt(value));
                    } else if (t == float.class) {
                        m.invoke(c, Float.parseFloat(value));
                    } else if (t == double.class) {
                        m.invoke(c, Double.parseDouble(value));
                    } else if (t == String.class) {
                        m.invoke(c, value);
                    } else {
                        continue;
                    }
                    return;
                } catch (Exception ignored) {
                    // not a property this stand-in supports
                }
            }
        }

        private static void invoke(Object c, String method, Class<?> type, Object value) {
            try {
                c.getClass().getMethod(method, type).invoke(c, value);
            } catch (Exception ignored) {
                // not a property this stand-in supports
            }
        }

        private void buildButtonGroups(Element groups) throws Exception {
            for (Element g : children(groups)) {
                ButtonGroup group = new ButtonGroup();
                for (Element m : children(g)) {
                    Component c = byId.get(m.getAttribute("id"));
                    if (c instanceof AbstractButton) group.add((AbstractButton) c);
                }
                if ("true".equals(g.getAttribute("bound"))) bind(g.getAttribute("name"), group);
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    private static String text(Element e, String valueAttr, String bundleAttr, String keyAttr) {
        if (e.hasAttribute(keyAttr)) {
            try {
                return ResourceBundle.getBundle(e.getAttribute(bundleAttr)).getString(e.getAttribute(keyAttr));
            } catch (RuntimeException ex) {
                return e.getAttribute(keyAttr);
            }
        }
        return e.hasAttribute(valueAttr) ? e.getAttribute(valueAttr) : null;
    }

    private static List<Element> children(Element e) {
        List<Element> list = new ArrayList<>();
        if (e == null) return list;
        for (Node n = e.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element) list.add((Element) n);
        }
        return list;
    }

    private static Element child(Element e, String tag) {
        if (e == null) return null;
        for (Element c : children(e)) {
            if (c.getTagName().equals(tag)) return c;
        }
        return null;
    }

    private static int intAttr(Element e, String name) {
        String v = e.getAttribute(name);
        return v.isEmpty() ? 0 : Integer.parseInt(v);
    }

    private static String capitalize(String s) {
        return s.isEmpty() ? s : s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1);
    }

    private static Field findField(Class<?> cls, String name) {
        for (Class<?> c = cls; c != null; c = c.getSuperclass()) {
            try {
                return c.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                // look in the superclass
            }
        }
        return null;
    }
}
