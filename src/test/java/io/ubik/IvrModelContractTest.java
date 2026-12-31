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
import io.ubik.ivr.IvrSortField;
import io.ubik.ivr.Language;
import io.ubik.ivr.ListIvrRequest;
import io.ubik.ivr.TransferType;
import io.ubik.ivr.UpdateIvrRequest;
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
 * Each virtual receptionist model holds exactly the fields of its schema in the public virtual
 * receptionist OpenAPI file, the classes reused from extensions too, each update leaf has its
 * setter, and each enum exactly its values.
 */
class IvrModelContractTest {

  private static final Map<String, Schema> SCHEMAS =
      PublicOpenAPI.IVR.model().getComponents().getSchemas();

  @Test
  void eachModelHasExactlyItsSchemaFields() {
    Map<Schema<?>, Class<?>> models = new LinkedHashMap<>();
    for (String name :
        new String[] {"IncomingCalls", "TransferConfig", "AfterAudioFileSettings", "GeneralSettings", "Owner", "OwnerAuthGroup"}) {
      models.put(SCHEMAS.get(name), classOf(name));
    }
    models.put(SCHEMAS.get("GetIVRResponse"), classOf("GetIvrResponse"));
    models.put(SCHEMAS.get("ListIVRResponse"), classOf("ListIvrResponse"));
    // Reused from extensions: the same fields in this file.
    models.put(SCHEMAS.get("TransferDestinationExtension"), classOf("extension.TransferDestinationExtension"));
    models.put(SCHEMAS.get("TransferDestinationIVR"), classOf("extension.TransferDestinationIvr"));
    assertModels(models);
  }

  @Test
  void eachUpdateLeafHasItsSetter() {
    Map<String, String> setters = new TreeMap<>();
    setters.put("description", "setDescription");
    setters.put("audio_file_id", "setAudioFileId");
    setters.put("language", "setLanguage");
    setters.put("incoming_calls", "setIncomingCalls");
    setters.put("general_settings.allow_extension_dialing", "setAllowExtensionDialing");
    setters.put("general_settings.owner_email_list", "setOwnerEmails");
    setters.put("general_settings.owner_auth_group_id_list", "setOwnerAuthGroupIds");
    setters.put("after_audio_file_settings.wait_nb_seconds", "setWaitNbSeconds");
    setters.put("after_audio_file_settings.play_audio_nb_times", "setPlayAudioNbTimes");
    setters.put("after_audio_file_settings.on_audio_complete", "setOnAudioComplete");

    TreeSet<String> leaves = new TreeSet<>();
    collectLeaves(SCHEMAS.get("DescriptorUpdate"), "", leaves);
    assertEquals(leaves, new TreeSet<>(setters.keySet()));

    TreeSet<String> declared = new TreeSet<>();
    for (Method method : UpdateIvrRequest.Builder.class.getDeclaredMethods()) {
      if (Modifier.isPublic(method.getModifiers()) && method.getName().startsWith("set")) {
        declared.add(method.getName());
      }
    }
    assertEquals(new TreeSet<>(setters.values()), declared);
  }

  // Groups are walked; the keys, a transfer and the wrapped values (a "value" property) are leaves.
  private static void collectLeaves(Schema<?> schema, String prefix, TreeSet<String> leaves) {
    for (Map.Entry<String, Schema> property : schema.getProperties().entrySet()) {
      String path = prefix + property.getKey();
      Schema<?> target = resolve(property.getValue());
      String name = refName(property.getValue());
      boolean group =
          target.getProperties() != null
              && !target.getProperties().containsKey("value")
              && !"IncomingCallsUpdate".equals(name)
              && !"IVRTransferConfig".equals(name);
      if (group) {
        collectLeaves(target, path + ".", leaves);
      } else {
        leaves.add(path);
      }
    }
  }

  private static String refName(Schema<?> schema) {
    String ref = schema.get$ref();
    if (ref == null && schema.getAllOf() != null && !schema.getAllOf().isEmpty()) {
      ref = ((Schema<?>) schema.getAllOf().get(0)).get$ref();
    }
    return ref == null ? null : ref.substring(ref.lastIndexOf('/') + 1);
  }

  private static Schema<?> resolve(Schema<?> schema) {
    String name = refName(schema);
    return name == null ? schema : SCHEMAS.get(name);
  }

  @Test
  void theIncomingCallsUpdateHasASetterForEachKey() {
    TreeSet<String> keys = new TreeSet<>(SCHEMAS.get("IncomingCallsUpdate").getProperties().keySet());
    assertEquals(keys, new TreeSet<>(SCHEMAS.get("IncomingCalls").getProperties().keySet()));
    TreeSet<String> setters = new TreeSet<>();
    for (Method method : io.ubik.ivr.IncomingCallsUpdate.Builder.class.getDeclaredMethods()) {
      if (Modifier.isPublic(method.getModifiers()) && method.getName().startsWith("set")) {
        setters.add(method.getName());
      }
    }
    assertEquals(setterNames(keys), setters);
  }

  @Test
  void eachEnumHasExactlyItsSchemaValues() {
    assertEnum(Operator.class, enumOf("Operation", "operator"));
    assertEnum(TransferType.class, enumOf("TransferConfig", "type"));
    assertEnum(TransferType.class, enumOf("IVRTransferConfig", "type"));
    assertEnum(Language.class, enumOf("GetIVRResponse", "language"));
    assertEnum(Language.class, enumOf("AddIVRRequest", "language"));
    Schema<?> languageUpdate = resolve((Schema<?>) SCHEMAS.get("DescriptorUpdate").getProperties().get("language"));
    List<String> updateValues = new ArrayList<>();
    for (Object value : ((Schema<?>) languageUpdate.getProperties().get("value")).getEnum()) {
      updateValues.add(String.valueOf(value));
    }
    assertEnum(Language.class, updateValues);
    List<String> sort = enumOf("Sort", "field_name");
    assertTrue(sort.remove(""), "an empty sort field sorts by creation time");
    assertTrue(sort.remove("org_id"), "every virtual receptionist listed has the client's org_id");
    assertEnum(IvrSortField.class, sort);
  }

  @Test
  void everyFilterFieldHasItsSetter() {
    List<String> fields = enumOf("Operation", "field_name");
    assertTrue(fields.remove("org_id"), "every virtual receptionist listed has the client's org_id");
    TreeSet<String> setters = new TreeSet<>();
    for (Method method : ListIvrRequest.Builder.class.getDeclaredMethods()) {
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
    assertEquals(ListIvrRequest.MAX_NB_PER_PAGE, nbPerPage.getMaximum().intValue());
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
      return Class.forName(simpleName.contains(".") ? "io.ubik." + simpleName : "io.ubik.ivr." + simpleName);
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
