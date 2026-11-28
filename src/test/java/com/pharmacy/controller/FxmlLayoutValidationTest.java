package com.pharmacy.controller;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Validates FXML layouts at compile/test time without requiring a full JavaFX UI display:
 * 1. Verifies all 8 FXML files are present on the classpath and well-formed XML.
 * 2. Verifies that specified fx:controller classes exist and have default constructors.
 * 3. Verifies that all onAction="#handler" methods exist on the respective controller.
 * 4. Verifies that all fx:id="elementId" fields exist on the respective controller.
 */
class FxmlLayoutValidationTest {

    private static final List<String> FXML_FILES = List.of(
            "/fxml/main-view.fxml",
            "/fxml/dashboard-view.fxml",
            "/fxml/medicine-view.fxml",
            "/fxml/supplier-view.fxml",
            "/fxml/customer-view.fxml",
            "/fxml/purchase-view.fxml",
            "/fxml/inventory-view.fxml",
            "/fxml/sales-view.fxml"
    );

    @Test
    void allFxmlFilesExistAndParseCorrectly() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        DocumentBuilder builder = factory.newDocumentBuilder();

        for (String path : FXML_FILES) {
            try (InputStream in = getClass().getResourceAsStream(path)) {
                assertNotNull(in, "FXML file must exist on classpath: " + path);
                Document doc = builder.parse(in);
                assertNotNull(doc.getDocumentElement(), "FXML root element must not be null: " + path);
            }
        }
    }

    @Test
    void allControllersExistAndHaveMatchingHandlersAndFields() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        DocumentBuilder builder = factory.newDocumentBuilder();

        for (String path : FXML_FILES) {
            try (InputStream in = getClass().getResourceAsStream(path)) {
                assertNotNull(in, "FXML file must exist: " + path);
                Document doc = builder.parse(in);
                Element root = doc.getDocumentElement();

                String controllerName = root.getAttribute("fx:controller");
                assertNotNull(controllerName, "FXML root must specify fx:controller: " + path);
                assertFalse(controllerName.isBlank(), "fx:controller must not be blank: " + path);

                Class<?> controllerClass = Class.forName(controllerName);
                assertNotNull(controllerClass.getDeclaredConstructor(),
                        "Controller must have no-arg constructor: " + controllerName);

                // Verify all onAction handlers
                NodeList allElements = doc.getElementsByTagName("*");
                for (int i = 0; i < allElements.getLength(); i++) {
                    Element el = (Element) allElements.item(i);
                    if (el.hasAttribute("onAction")) {
                        String handler = el.getAttribute("onAction");
                        if (handler.startsWith("#")) {
                            String methodName = handler.substring(1);
                            assertTrue(hasActionMethod(controllerClass, methodName),
                                    "Controller " + controllerName + " must define action handler '" + methodName +
                                            "' referenced in " + path);
                        }
                    }
                    if (el.hasAttribute("fx:id")) {
                        String fieldName = el.getAttribute("fx:id");
                        assertTrue(hasField(controllerClass, fieldName),
                                "Controller " + controllerName + " must declare field '" + fieldName +
                                        "' for fx:id in " + path);
                    }
                }
            }
        }
    }

    private boolean hasActionMethod(Class<?> clazz, String name) {
        Class<?> current = clazz;
        while (current != null && current != Object.class) {
            for (Method m : current.getDeclaredMethods()) {
                if (m.getName().equals(name)) {
                    // JavaFX onAction method can have 0 parameters or 1 parameter (ActionEvent)
                    if (m.getParameterCount() <= 1) {
                        return true;
                    }
                }
            }
            current = current.getSuperclass();
        }
        return false;
    }

    private boolean hasField(Class<?> clazz, String name) {
        Class<?> current = clazz;
        while (current != null && current != Object.class) {
            for (Field f : current.getDeclaredFields()) {
                if (f.getName().equals(name)) {
                    return true;
                }
            }
            current = current.getSuperclass();
        }
        return false;
    }
}
