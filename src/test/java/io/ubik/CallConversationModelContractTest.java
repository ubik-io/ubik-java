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

import com.google.gson.annotations.SerializedName;
import io.swagger.v3.oas.models.media.Schema;
import io.ubik.callconversation.Action;
import io.ubik.callconversation.ChangeNoticeResourceType;
import io.ubik.callconversation.MessageType;
import io.ubik.callconversation.ResourceType;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * Each call conversation model holds exactly the fields of its schema in the public call
 * conversations OpenAPI file, and each enum exactly its values.
 */
class CallConversationModelContractTest {

  private static final Map<String, Schema> SCHEMAS =
      PublicOpenAPI.CALL_CONVERSATIONS.model().getComponents().getSchemas();

  @Test
  void eachModelHasExactlyItsSchemaFields() {
    Map<Schema<?>, Class<?>> models = new LinkedHashMap<>();
    for (String name :
        new String[] {
          "CallConversation", "Invitation", "User", "Author", "MessageList", "ReadStatus", "Message",
          "Reaction", "MessageReply", "ResourceRef", "UserView", "ChangeNotice"
        }) {
      models.put(SCHEMAS.get(name), classOf(name));
    }
    models.put(property("User", "auth_user"), classOf("AuthUser"));
    models.put(property("ResourceRef", "extension"), classOf("ExtensionView"));
    models.put(property("ResourceRef", "phone"), classOf("PhoneView"));
    models.put(property("ResourceRef", "ivr"), classOf("IvrView"));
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
        Schema<?> p = properties.get(name.value());
        if (p != null && "int64".equals(p.getFormat())) {
          assertEquals(long.class, field.getType(), where + "." + name.value() + " is int64");
        }
      }
      assertEquals(new TreeSet<>(properties.keySet()), java, where);
    }
  }

  @Test
  void eachEnumHasExactlyItsSchemaValues() {
    assertEnum(ResourceType.class, enumOf(property("ResourceRef", "resource_type")));
    assertEnum(ChangeNoticeResourceType.class, enumOf(property("ChangeNotice", "resource_type")));
    assertEnum(Action.class, enumOf(property("ChangeNotice", "action")));
  }

  @Test
  void theMessageTypesAreTheOnesTheFileNames() {
    // message_type is a string whose description names its values in capitals.
    String description = property("Message", "message_type").getDescription();
    TreeSet<String> named = new TreeSet<>();
    Matcher m = Pattern.compile("\\b([A-Z]{2,}(?:_[A-Z]+)*)\\b").matcher(description);
    while (m.find()) {
      named.add(m.group(1));
    }
    assertEquals(true, named.remove("UBIK"), "the description says UBIK writes message_key");
    assertEquals(6, named.size(), String.valueOf(named));
    assertEnum(MessageType.class, new ArrayList<>(named));
  }

  private static Schema<?> property(String schema, String name) {
    return (Schema<?>) SCHEMAS.get(schema).getProperties().get(name);
  }

  private static Class<?> classOf(String simpleName) {
    try {
      return Class.forName("io.ubik.callconversation." + simpleName);
    } catch (ClassNotFoundException e) {
      throw new AssertionError(e);
    }
  }

  private static List<String> enumOf(Schema<?> s) {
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
