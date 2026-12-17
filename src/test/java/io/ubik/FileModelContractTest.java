/*
 * Copyright 2026 UBIK inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.ubik;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.annotations.SerializedName;
import io.swagger.v3.oas.models.media.Schema;
import io.ubik.audio.ConversionStatus;
import io.ubik.cdr.Operator;
import io.ubik.storage.FileSortField;
import io.ubik.storage.ListFileRequest;
import io.ubik.storage.Status;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * Each files and audio files model holds exactly the fields of its schema in
 * the public OpenAPI files, each enum exactly its values, and the list
 * request a setter per filter field.
 */
class FileModelContractTest {

  private static final Map<String, Schema> FILES = PublicOpenAPI.FILES.model().getComponents().getSchemas();
  private static final Map<String, Schema> AUDIO = PublicOpenAPI.AUDIO.model().getComponents().getSchemas();

  @Test
  void eachModelHasExactlyItsSchemaFields() {
    Map<Schema<?>, Class<?>> models = new LinkedHashMap<>();
    for (String name : new String[] {"FileDescriptor", "PublicGetFileResponse", "FileUpdate", "ListFileResponse"}) {
      models.put(FILES.get(name), classOf("storage." + name));
    }
    for (String name :
        new String[] {"AddAudioFileResponse", "ConversionUpdate", "ConversionUpdateAudioFile", "OriginalFile"}) {
      models.put(AUDIO.get(name), classOf("audio." + name));
    }
    for (Map.Entry<Schema<?>, Class<?>> model : models.entrySet()) {
      Map<String, Schema> properties = model.getKey().getProperties();
      String where = model.getValue().getSimpleName();
      TreeSet<String> java = new TreeSet<>();
      for (Field field : model.getValue().getDeclaredFields()) {
        SerializedName name = field.getAnnotation(SerializedName.class);
        if (name == null) {
          continue;
        }
        java.add(name.value());
        Schema<?> property = properties.get(name.value());
        if (property != null && "int64".equals(property.getFormat())) {
          assertEquals(long.class, field.getType(), where + "." + name.value() + " is int64");
        }
      }
      assertEquals(new TreeSet<>(properties.keySet()), java, where);
    }
  }

  @Test
  void eachEnumHasExactlyItsSchemaValues() {
    List<String> fileStatuses = enumOf(FILES, "Status", null);
    List<String> withEmpty = new ArrayList<>(fileStatuses);
    withEmpty.add("");
    // The files' 13 statuses, and "" that only a conversion message sends.
    assertEnum(Status.class, withEmpty);
    assertEquals(withEmpty, enumOf(AUDIO, "ConversionUpdateAudioFile", "status"));
    assertEquals(fileStatuses, enumOf(AUDIO, "AddAudioFileResponse", "status"));
    assertEnum(ConversionStatus.class, enumOf(AUDIO, "ConversionUpdate", "status"));
    assertEnum(Operator.class, enumOf(FILES, "Operation", "operator"));
    List<String> sort = enumOf(FILES, "Sort", "field_name");
    assertTrue(sort.remove(""), "an empty sort field sorts by id");
    assertTrue(sort.remove("org_id"), "every file listed has the client's org_id");
    assertEnum(FileSortField.class, sort);
  }

  @Test
  void everyFilterFieldHasItsSetter() {
    List<String> fields = enumOf(FILES, "Operation", "field_name");
    assertTrue(fields.remove("org_id"), "every file listed has the client's org_id");
    TreeSet<String> setters = new TreeSet<>();
    for (Method method : ListFileRequest.Builder.class.getDeclaredMethods()) {
      String name = method.getName();
      if (Modifier.isPublic(method.getModifiers())
          && name.startsWith("set")
          && !name.equals("setSort")
          && !name.equals("setNbPerPage")
          && !name.equals("setPage")) {
        setters.add(name);
      }
    }
    assertEquals(new TreeSet<>(List.of("setId")), setters);
    assertEquals(List.of("id"), fields);
  }

  @Test
  void thePageSizeLimitIsTheFiles() {
    Schema<?> nbPerPage = (Schema<?>) FILES.get("Limit").getProperties().get("nb_per_page");
    assertEquals(ListFileRequest.MAX_NB_PER_PAGE, nbPerPage.getMaximum().intValue());
  }

  private static Class<?> classOf(String name) {
    try {
      return Class.forName("io.ubik." + name);
    } catch (ClassNotFoundException e) {
      throw new AssertionError(e);
    }
  }

  private static List<String> enumOf(Map<String, Schema> schemas, String schema, String property) {
    Schema<?> s = schemas.get(schema);
    if (property != null) {
      s = (Schema<?>) s.getProperties().get(property);
    }
    List<String> values = new ArrayList<>();
    for (Object value : s.getEnum()) {
      values.add(String.valueOf(value));
    }
    return values;
  }

  private static <E extends Enum<E>> void assertEnum(Class<E> type, List<String> wire) {
    List<String> java = new ArrayList<>();
    for (E constant : type.getEnumConstants()) {
      if (!constant.name().equals("UNRECOGNIZED")) {
        try {
          java.add((String) type.getMethod("getValue").invoke(constant));
        } catch (ReflectiveOperationException e) {
          throw new AssertionError(e);
        }
      }
    }
    assertEquals(new TreeSet<>(wire), new TreeSet<>(java), type.getSimpleName());
  }
}
