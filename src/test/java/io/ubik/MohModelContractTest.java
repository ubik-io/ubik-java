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
import io.ubik.cdr.Operator;
import io.ubik.moh.AudioFileType;
import io.ubik.moh.ListMohRequest;
import io.ubik.moh.MohSortField;
import io.ubik.moh.SystemAudioFileId;
import io.ubik.moh.UpdateMohRequest;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * Each music on hold model holds exactly the fields of its schema in the public music on hold
 * OpenAPI file, each update part has its setter, and each enum exactly its values.
 */
class MohModelContractTest {

  private static final Map<String, Schema> SCHEMAS =
      PublicOpenAPI.MOH.model().getComponents().getSchemas();

  @Test
  void eachModelHasExactlyItsSchemaFields() {
    Map<Schema<?>, Class<?>> models = new LinkedHashMap<>();
    for (String name :
        new String[] {"GetMohResponse", "ListMohResponse", "OrderedFile", "AudioFile", "SystemAudioFile", "Owner", "OwnerAuthGroup"}) {
      models.put(SCHEMAS.get(name), classOf(name));
    }
    assertModels(models);
  }

  @Test
  void eachUpdatePartHasItsSetter() {
    Map<String, String> setters = new TreeMap<>();
    setters.put("description", "setDescription");
    setters.put("audio_file_list", "setAudioFiles");
    setters.put("owner_email_list", "setOwnerEmails");
    setters.put("owner_auth_group_id_list", "setOwnerAuthGroupIds");
    assertEquals(new TreeSet<>(SCHEMAS.get("DescriptorUpdate").getProperties().keySet()), new TreeSet<>(setters.keySet()));

    TreeSet<String> declared = new TreeSet<>();
    for (Method method : UpdateMohRequest.Builder.class.getDeclaredMethods()) {
      if (Modifier.isPublic(method.getModifiers()) && method.getName().startsWith("set")) {
        declared.add(method.getName());
      }
    }
    assertEquals(new TreeSet<>(setters.values()), declared);
  }

  @Test
  void theAudioFileListLimitIsTheFiles() {
    // The SDK leaves the 16-file limit to the API; this test notices if the file changes it.
    Schema<?> list = (Schema<?>) SCHEMAS.get("DescriptorUpdate").getProperties().get("audio_file_list");
    Schema<?> target = list.get$ref() != null ? SCHEMAS.get(list.get$ref().substring(list.get$ref().lastIndexOf('/') + 1)) : list;
    if (target.getProperties() == null && list.getAllOf() != null) {
      Schema<?> first = (Schema<?>) list.getAllOf().get(0);
      target = SCHEMAS.get(first.get$ref().substring(first.get$ref().lastIndexOf('/') + 1));
    }
    Schema<?> value = (Schema<?>) target.getProperties().get("value");
    assertEquals(16, value.getMaxItems().intValue());
    assertEquals(
        new TreeSet<>(List.of("audio_file", "order")),
        new TreeSet<>(SCHEMAS.get("OrderedFileUpdate").getProperties().keySet()));
    assertEquals(
        new TreeSet<>(List.of("file_type", "id")),
        new TreeSet<>(SCHEMAS.get("AudioFileUpdate").getProperties().keySet()));
  }

  @Test
  void eachEnumHasExactlyItsSchemaValues() {
    assertEnum(Operator.class, enumOf("Operation", "operator"));
    assertEnum(AudioFileType.class, enumOf("AudioFile", "file_type"));
    assertEnum(AudioFileType.class, enumOf("AudioFileUpdate", "file_type"));
    assertEnum(SystemAudioFileId.class, enumOf("SystemAudioFile", "id"));
    List<String> sort = enumOf("Sort", "field_name");
    assertTrue(sort.remove(""), "an empty sort field sorts by description");
    assertEnum(MohSortField.class, sort);
  }

  @Test
  void everyFilterFieldHasItsSetter() {
    List<String> fields = enumOf("Operation", "field_name");
    TreeSet<String> setters = new TreeSet<>();
    for (Method method : ListMohRequest.Builder.class.getDeclaredMethods()) {
      String name = method.getName();
      if (Modifier.isPublic(method.getModifiers())
          && name.startsWith("set")
          && !name.equals("setSort")
          && !name.equals("setNbPerPage")
          && !name.equals("setPage")) {
        setters.add(name);
      }
    }
    assertEquals(setterNames(fields), setters);
  }

  @Test
  void thePageSizeLimitIsTheFiles() {
    Schema<?> nbPerPage = (Schema<?>) SCHEMAS.get("Limit").getProperties().get("nb_per_page");
    assertEquals(ListMohRequest.MAX_NB_PER_PAGE, nbPerPage.getMaximum().intValue());
  }

  private static TreeSet<String> setterNames(Iterable<String> fields) {
    TreeSet<String> expected = new TreeSet<>();
    for (String field : fields) {
      StringBuilder setter = new StringBuilder("set");
      for (String part : field.split("_")) {
        setter.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
      }
      expected.add(setter.toString());
    }
    return expected;
  }

  private static void assertModels(Map<Schema<?>, Class<?>> models) {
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

  private static Class<?> classOf(String simpleName) {
    try {
      return Class.forName(simpleName.contains(".") ? "io.ubik." + simpleName : "io.ubik.moh." + simpleName);
    } catch (ClassNotFoundException e) {
      throw new AssertionError(e);
    }
  }

  private static List<String> enumOf(String schema, String property) {
    Schema<?> s = SCHEMAS.get(schema);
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
