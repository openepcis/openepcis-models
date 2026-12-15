/*
 * Copyright 2022-2026 benelog GmbH & Co. KG
 *
 *     Licensed under the Apache License, Version 2.0 (the "License");
 *     you may not use this file except in compliance with the License.
 *     You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 *     Unless required by applicable law or agreed to in writing, software
 *     distributed under the License is distributed on an "AS IS" BASIS,
 *     WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *     See the License for the specific language governing permissions and
 *     limitations under the License.
 */
package io.openepcis.model.gs1webvocab;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.xml.bind.JAXBElement;
import jakarta.xml.bind.Marshaller;
import jakarta.xml.bind.annotation.XmlType;
import java.io.StringWriter;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import javax.xml.namespace.QName;
import org.eclipse.persistence.jaxb.JAXBContextFactory;
import org.junit.jupiter.api.Test;

/**
 * Quarkus builds one JAXB context over every annotated class it finds, so one wrong propOrder entry
 * here turns every XML answer of an application into 500 (EclipseLink-50012).
 */
class JaxbContextTest {

  @Test
  void everyAnnotatedClassBuildsOneContext() throws IOException, URISyntaxException {
    final Path root =
        Path.of(ProductXMLImpl.class.getProtectionDomain().getCodeSource().getLocation().toURI());
    final Path pkg = root.resolve("io/openepcis/model/gs1webvocab");
    final List<Class<?>> classes;
    try (Stream<Path> files = Files.list(pkg)) {
      classes =
          files
              .map(p -> p.getFileName().toString())
              .filter(n -> n.endsWith(".class"))
              .map(n -> load("io.openepcis.model.gs1webvocab." + n.substring(0, n.length() - 6)))
              .filter(c -> c.isAnnotationPresent(XmlType.class))
              .<Class<?>>map(c -> c)
              .toList();
    }
    assertTrue(classes.contains(ProductXMLImpl.class));
    assertTrue(classes.contains(OrganizationXMLImpl.Owns.class), "nested classes count too");
    assertDoesNotThrow(
        () -> JAXBContextFactory.createContext(classes.toArray(new Class<?>[0]), null));
  }

  private static Class<?> load(final String name) {
    try {
      return Class.forName(name);
    } catch (ClassNotFoundException e) {
      throw new IllegalStateException(e);
    }
  }

  /** The fields are plural, the schema's elements are not: one element per image and size code. */
  @Test
  void productWritesImageAndSizeCodeElements() throws Exception {
    final ProductXMLImpl product = new ProductXMLImpl();
    product.setImages(List.of(new ReferencedFileDetailsXMLImpl(), new ReferencedFileDetailsXMLImpl()));
    product.setSizeCodes(List.of(new SizeCodeDetailsXMLImpl()));
    final Marshaller marshaller =
        JAXBContextFactory.createContext(new Class<?>[] {ProductXMLImpl.class}, null).createMarshaller();
    final StringWriter xml = new StringWriter();
    marshaller.marshal(new JAXBElement<>(new QName("product"), ProductXMLImpl.class, product), xml);
    final String out = xml.toString();
    assertTrue(out.split("<image[ />]", -1).length - 1 == 2, out);
    assertTrue(out.split("<sizeCode[ />]", -1).length - 1 == 1, out);
    assertTrue(!out.contains("<images") && !out.contains("<sizeCodes"), out);
  }
}
