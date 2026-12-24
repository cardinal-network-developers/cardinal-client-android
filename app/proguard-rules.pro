# What R8 may not rename or leave out, each with why. What the manifest names,
# AIDL, enums and native methods are kept by the tools' own rules, and the
# libraries bring theirs.

# The library Apps is drawn by calls these three by name, and nothing here
# does (native/src/lib.rs).
-keepclassmembers class network.cardinal.client.look.Look {
    int[] measure(java.lang.String);
    void heard();
    void picture(java.lang.String, byte[]);
}

# Android keeps these two for a screen that was closed, by Java's
# serialization: by the names of the class and of its fields. The version put
# in over this one reads them, and its names must be the same.
-keepnames class network.cardinal.client.Id, network.cardinal.client.ConversationId
-keepclassmembers class network.cardinal.client.Id, network.cardinal.client.ConversationId {
    static final long serialVersionUID;
    !static !transient <fields>;
}

# A crash says where it was, once mapping.txt has read it.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
