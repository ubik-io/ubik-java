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
import io.ubik.extension.ExtensionSortField;
import io.ubik.extension.ListExtensionRequest;
import io.ubik.extension.UpdateExtensionRequest;
import io.ubik.org.Address;
import io.ubik.phonenumber.HolidayType;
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
 * Each extension model holds exactly the fields of its schema in the public
 * extension OpenAPI file, the classes reused from phones and phone numbers
 * too, each update leaf has its setter, and each enum exactly its values.
 */
class ExtensionModelContractTest {

  private static final Map<String, Schema> SCHEMAS =
      PublicOpenAPI.EXTENSION.model().getComponents().getSchemas();

  @Test
  void eachModelHasExactlyItsSchemaFields() {
    Map<Schema<?>, Class<?>> models = new LinkedHashMap<>();
    String[] names = {
      "GetExtensionResponse", "ListExtensionResponse", "IncomingCalls", "PhoneListConfig", "TransferConfig",
      "TransferDestinationCellphone", "TransferDestinationExtension", "VoicemailConfig", "Holidays", "Holiday",
      "VoicemailSettings", "VoicemailNotification", "VoicemailSettingsAudioFiles", "GeneralSettings", "Owner", "OwnerAuthGroup",
      "AnnouncementSettings", "VoicemailNotificationEmail"
    };
    for (String name : names) {
      models.put(SCHEMAS.get(name), classOf(name));
    }
    models.put(SCHEMAS.get("TransferDestinationIVR"), classOf("TransferDestinationIvr"));
    // Reused from phones: the same fields in this file.
    models.put(SCHEMAS.get("GetPhoneResponse"), classOf("phone.PublicGetPhoneResponse"));
    models.put(SCHEMAS.get("PhoneAnnouncementSettings"), classOf("phone.AnnouncementSettings"));
    for (String name :
        new String[] {
          "GetMohClassResponse", "OrderedFile", "AudioFile", "GetUserResponse", "GetUserResponseAuthUser",
          "PublicRegistration", "PingResult", "CallRecordingSettings"
        }) {
      models.put(SCHEMAS.get(name), classOf("phone." + name));
    }
    models.put(SCHEMAS.get("APICallerID"), classOf("phone.ApiCallerId"));
    models.put(SCHEMAS.get("Address"), Address.class);
    // Reused from phone numbers.
    for (String name : new String[] {"Schedule", "TimeInterval", "FixedHoliday"}) {
      models.put(SCHEMAS.get(name), classOf("phonenumber." + name));
    }
    assertModels(models);
  }

  @Test
  void theReusedScheduleUpdateHasADayForEachOfThisFilesDays() {
    TreeSet<String> days = new TreeSet<>(SCHEMAS.get("ScheduleUpdate").getProperties().keySet());
    TreeSet<String> setters = new TreeSet<>();
    for (Method method : io.ubik.phonenumber.ScheduleUpdate.Builder.class.getDeclaredMethods()) {
      if (Modifier.isPublic(method.getModifiers()) && method.getName().startsWith("set")) {
        setters.add(method.getName());
      }
    }
    assertEquals(setterNames(days), setters);
  }

  @Test
  void eachUpdateLeafHasItsSetter() {
    // Each leaf of DescriptorUpdate, as a path, and the setter that sends it.
    Map<String, String> setters = new TreeMap<>();
    setters.put("description", "setDescription");
    setters.put("incoming_calls_open", "setIncomingCallsOpen");
    setters.put("incoming_calls_closed", "setIncomingCallsClosed");
    setters.put("business_hours", "setBusinessHours");
    setters.put("holidays.holiday_list", "setHolidays");
    setters.put("voicemail_settings.notification", "setVoicemailNotification");
    setters.put("voicemail_settings.password", "setVoicemailPassword");
    setters.put("voicemail_settings.audio_files.unavailable_file_id", "setVoicemailUnavailableFileId");
    setters.put("voicemail_settings.audio_files.temporary_file_id", "setVoicemailTemporaryFileId");
    setters.put("voicemail_settings.audio_files.name_file_id", "setVoicemailNameFileId");
    setters.put("general_settings.internal_extension_only", "setInternalExtensionOnly");
    setters.put("general_settings.owner_email_list", "setOwnerEmails");
    setters.put("general_settings.owner_auth_group_id_list", "setOwnerAuthGroupIds");
    setters.put("general_settings.timezone", "setTimezone");
    setters.put("announcement_settings.audio_file_id", "setAnnouncementAudioFileId");
    setters.put("announcement_settings.only_if_phone_records", "setAnnouncementOnlyIfPhoneRecords");
    setters.put("announcement_settings.skip_if_announcement_played", "setAnnouncementSkipIfAnnouncementPlayed");

    TreeSet<String> leaves = new TreeSet<>();
    collectLeaves(SCHEMAS.get("DescriptorUpdate"), "", leaves);
    assertEquals(leaves, new TreeSet<>(setters.keySet()));

    TreeSet<String> declared = new TreeSet<>();
    for (Method method : UpdateExtensionRequest.Builder.class.getDeclaredMethods()) {
      if (Modifier.isPublic(method.getModifiers()) && method.getName().startsWith("set")) {
        declared.add(method.getName());
      }
    }
    assertEquals(new TreeSet<>(setters.values()), declared);
  }

  // Groups are walked; the incoming calls parts, the schedule, the notification
  // and the wrapped values (a "value" property) are leaves.
  private static void collectLeaves(Schema<?> schema, String prefix, TreeSet<String> leaves) {
    for (Map.Entry<String, Schema> property : schema.getProperties().entrySet()) {
      String path = prefix + property.getKey();
      Schema<?> target = resolve(property.getValue());
      String name = refName(property.getValue());
      boolean group =
          target.getProperties() != null
              && !target.getProperties().containsKey("value")
              && !"IncomingCallsUpdate".equals(name)
              && !"ScheduleUpdate".equals(name)
              && !"ExtensionVoicemailNotification".equals(name);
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
  void theIncomingCallsUpdateHasASetterForEachPart() {
    TreeSet<String> parts = new TreeSet<>(SCHEMAS.get("IncomingCallsUpdate").getProperties().keySet());
    TreeSet<String> setters = new TreeSet<>();
    for (Method method : io.ubik.extension.IncomingCallsUpdate.Builder.class.getDeclaredMethods()) {
      if (Modifier.isPublic(method.getModifiers()) && method.getName().startsWith("set")) {
        setters.add(method.getName());
      }
    }
    assertEquals(setterNames(parts), setters);
  }

  @Test
  void eachEnumHasExactlyItsSchemaValues() {
    assertEnum(Operator.class, enumOf("Operation", "operator"));
    assertEnum(HolidayType.class, enumOf("Holiday", "type"));
    assertEnum(HolidayType.class, enumOf("ExtensionHoliday", "type"));
    List<String> sort = enumOf("Sort", "field_name");
    assertTrue(sort.remove(""), "an empty sort field sorts by number");
    assertTrue(sort.remove("org_id"), "every extension listed has the client's org_id");
    assertEnum(ExtensionSortField.class, sort);
  }

  @Test
  void everyFilterFieldHasItsSetter() {
    List<String> fields = enumOf("Operation", "field_name");
    assertTrue(fields.remove("org_id"), "every extension listed has the client's org_id");
    TreeSet<String> setters = new TreeSet<>();
    for (Method method : ListExtensionRequest.Builder.class.getDeclaredMethods()) {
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
    assertEquals(ListExtensionRequest.MAX_NB_PER_PAGE, nbPerPage.getMaximum().intValue());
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
      if (model.getValue() == io.ubik.phone.PublicGetPhoneResponse.class) {
        // An extension's answer leaves out its phones' owners: the getters say so.
        assertEquals(true, java.remove("owner_list"));
        assertEquals(true, java.remove("owner_auth_group_list"));
      }
      assertEquals(new TreeSet<>(properties.keySet()), java, where);
    }
  }

  private static Class<?> classOf(String simpleName) {
    try {
      return Class.forName(simpleName.contains(".") ? "io.ubik." + simpleName : "io.ubik.extension." + simpleName);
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
