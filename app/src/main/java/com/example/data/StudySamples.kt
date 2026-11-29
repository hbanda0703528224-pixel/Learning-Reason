package com.example.data

import com.example.model.StudySample

enum class SampleCategory {
    BASICS,
    CONTROL_FLOW,
    OOP_ERRORS,
    SECURITY_OBFUSCATION
}

data class LibraryCodeSample(
    val sample: StudySample,
    val category: SampleCategory,
    val explanationNy: String,
    val explanationEn: String,
    val javaReference: String
)

object StudySamples {

    val libraryItems: List<LibraryCodeSample> = listOf(
        LibraryCodeSample(
            sample = StudySample(
                id = "pattern_variables",
                titleNy = "Ma Variable, Nambala & StringBuilder",
                titleEn = "Variables, Constants & StringBuilder",
                subtitleNy = "Momwe Smali imasungira nambala (const/4) ndi kulumikiza mawu mu Java.",
                subtitleEn = "How Smali loads constants (const/4) and builds concatenated Strings.",
                badge = "BASICS",
                fileName = "GreetingHelper.smali",
                smaliContent = """
                    .class public Lcom/study/GreetingHelper;
                    .super Ljava/lang/Object;

                    .method public static buildGreeting(Ljava/lang/String;I)Ljava/lang/String;
                        .locals 2
                        new-instance v0, Ljava/lang/StringBuilder;
                        invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
                        const-string v1, "Moni "
                        invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
                        invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
                        const-string v1, " #"
                        invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
                        invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
                        invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
                        move-result-object v0
                        return-object v0
                    .end method
                """.trimIndent()
            ),
            category = SampleCategory.BASICS,
            explanationNy = "Mu Smali, mawu ophatikizana (+) m'Java amakhala StringBuilder.append(). Ma parameter p0 ndi p1 amakhala arg0 (String) ndi arg1 (int).",
            explanationEn = "Java string concatenation compiles to StringBuilder.append() calls in Smali. Parameters p0 and p1 map to the static method's String and int arguments.",
            javaReference = """
                public class GreetingHelper {
                    public static String buildGreeting(String name, int code) {
                        return "Moni " + name + " #" + code;
                    }
                }
            """.trimIndent()
        ),
        LibraryCodeSample(
            sample = StudySample(
                id = "pattern_if_else",
                titleNy = "Zosankha za If / Else (Branches)",
                titleEn = "If / Else Conditional Branches",
                subtitleNy = "Onani momwe if-ge ndi if-eqz zimagawira njira ziwiri za Java.",
                subtitleEn = "See how if-ge and if-eqz branch execution into Java if/else blocks.",
                badge = "CONTROL FLOW",
                fileName = "ScoreGrader.smali",
                smaliContent = """
                    .class public Lcom/study/ScoreGrader;
                    .super Ljava/lang/Object;

                    .method public static evaluate(I)Ljava/lang/String;
                        .locals 1
                        const/16 v0, 0x32
                        if-lt p0, v0, :cond_pass
                        const-string v0, "Repeat"
                        return-object v0

                        :cond_pass
                        const-string v0, "Pass"
                        return-object v0
                    .end method
                """.trimIndent()
            ),
            category = SampleCategory.CONTROL_FLOW,
            explanationNy = "0x32 mu hex ndi 50 mu decimal. Ngati p0 < 50 (if-lt silumpha), imabweza 'Repeat'; ngati p0 >= 50, imalumpha ku :cond_pass n'kubweza 'Pass'.",
            explanationEn = "0x32 in hex equals 50. When score < 50 it falls through to return \"Repeat\"; otherwise if-lt branches to :cond_pass and returns \"Pass\".",
            javaReference = """
                public class ScoreGrader {
                    public static String evaluate(int score) {
                        if (score < 50) {
                            return "Repeat";
                        }
                        return "Pass";
                    }
                }
            """.trimIndent()
        ),
        LibraryCodeSample(
            sample = StudySample(
                id = "pattern_loop",
                titleNy = "Loop ya For / While",
                titleEn = "For / While Loop Counter",
                subtitleNy = "Momwe add-int/lit8 ndi goto zimapangira for-loop mu bytecode.",
                subtitleEn = "How add-int/lit8 and goto form a standard Java for-loop.",
                badge = "CONTROL FLOW",
                fileName = "SumLoop.smali",
                smaliContent = """
                    .class public Lcom/study/SumLoop;
                    .super Ljava/lang/Object;

                    .method public static sumUpTo(I)I
                        .locals 2
                        const/4 v0, 0x0
                        const/4 v1, 0x1

                        :goto_loop
                        if-gt v1, p0, :cond_done
                        add-int/2addr v0, v1
                        add-int/lit8 v1, v1, 0x1
                        goto :goto_loop

                        :cond_done
                        return v0
                    .end method
                """.trimIndent()
            ),
            category = SampleCategory.CONTROL_FLOW,
            explanationNy = "Register v0 ndi 'sum' (0) ndipo v1 ndi 'i' (1). Pamene v1 <= p0, imawonjezera v1 ku v0 ndi kukweza v1 ndi 1 pogwiritsa ntchito add-int/lit8 kenako goto :goto_loop.",
            explanationEn = "Register v0 holds sum = 0 and v1 holds i = 1. Each iteration adds i to sum, increments i with add-int/lit8, and jumps back via goto.",
            javaReference = """
                public class SumLoop {
                    public static int sumUpTo(int n) {
                        int sum = 0;
                        for (int i = 1; i <= n; i++) {
                            sum += i;
                        }
                        return sum;
                    }
                }
            """.trimIndent()
        ),
        LibraryCodeSample(
            sample = StudySample(
                id = "pattern_switch",
                titleNy = "Packed-Switch (Switch / Case)",
                titleEn = "Packed-Switch Table",
                subtitleNy = "Momwe Java switch(int) imasinthidwa kukhala packed-switch mu Smali.",
                subtitleEn = "How Java switch statements compile into Dalvik packed-switch tables.",
                badge = "CONTROL FLOW",
                fileName = "DayMapper.smali",
                smaliContent = """
                    .class public Lcom/study/DayMapper;
                    .super Ljava/lang/Object;

                    .method public static dayName(I)Ljava/lang/String;
                        .locals 1
                        packed-switch p0, :pswitch_data
                        const-string v0, "Other"
                        return-object v0

                        :pswitch_0
                        const-string v0, "Monday"
                        return-object v0

                        :pswitch_1
                        const-string v0, "Tuesday"
                        return-object v0

                        :pswitch_2
                        const-string v0, "Wednesday"
                        return-object v0

                        :pswitch_data
                        .packed-switch 0x1
                            :pswitch_0
                            :pswitch_1
                            :pswitch_2
                        .end packed-switch
                    .end method
                """.trimIndent()
            ),
            category = SampleCategory.CONTROL_FLOW,
            explanationNy = "Pamene ma case ali otsatizana (1, 2, 3), compiler imapanga .packed-switch table yomwe imalumpha mwachangu ku label yoyenera.",
            explanationEn = "Consecutive integer cases (1, 2, 3) compile into a .packed-switch jump table for O(1) dispatch.",
            javaReference = """
                public class DayMapper {
                    public static String dayName(int day) {
                        switch (day) {
                            case 1: return "Monday";
                            case 2: return "Tuesday";
                            case 3: return "Wednesday";
                            default: return "Other";
                        }
                    }
                }
            """.trimIndent()
        ),
        LibraryCodeSample(
            sample = StudySample(
                id = "pattern_oop_fields",
                titleNy = "Class, Constructor & Fields (OOP)",
                titleEn = "Class Fields, Constructor & Getter",
                subtitleNy = "Momwe iget-object ndi iput-object zimagwirira ntchito pa ma object.",
                subtitleEn = "How instance fields are written with iput-object and read with iget-object.",
                badge = "OOP",
                fileName = "StudentProfile.smali",
                smaliContent = """
                    .class public Lcom/study/StudentProfile;
                    .super Ljava/lang/Object;

                    .field private name:Ljava/lang/String;
                    .field private level:I

                    .method public constructor <init>(Ljava/lang/String;I)V
                        .locals 0
                        invoke-direct {p0}, Ljava/lang/Object;-><init>()V
                        iput-object p1, p0, Lcom/study/StudentProfile;->name:Ljava/lang/String;
                        iput p2, p0, Lcom/study/StudentProfile;->level:I
                        return-void
                    .end method

                    .method public getSummary()Ljava/lang/String;
                        .locals 2
                        new-instance v0, Ljava/lang/StringBuilder;
                        invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
                        iget-object v1, p0, Lcom/study/StudentProfile;->name:Ljava/lang/String;
                        invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
                        const-string v1, " - L"
                        invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
                        iget v1, p0, Lcom/study/StudentProfile;->level:I
                        invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
                        invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
                        move-result-object v0
                        return-object v0
                    .end method
                """.trimIndent()
            ),
            category = SampleCategory.OOP_ERRORS,
            explanationNy = "Mu ma method omwe si static, p0 nthawi zonse ndi 'this'. Constructor (<init>) imayamba ndi invoke-direct Object.<init>() isanasunge ma field ndi iput.",
            explanationEn = "In instance methods, p0 is always 'this'. Constructors (<init>) call Object.<init>() first before storing fields with iput/iput-object.",
            javaReference = """
                public class StudentProfile {
                    private String name;
                    private int level;

                    public StudentProfile(String name, int level) {
                        this.name = name;
                        this.level = level;
                    }

                    public String getSummary() {
                        return this.name + " - L" + this.level;
                    }
                }
            """.trimIndent()
        ),
        LibraryCodeSample(
            sample = StudySample(
                id = "sample_obfuscated",
                titleNy = "Class Yobisika (Base64 + URL)",
                titleEn = "Obfuscated Class (Base64 + URL)",
                subtitleNy = "Onani momwe mayina aafupi (a.a.a) ndi mawu a Base64 amamasulidwa kukhala Java.",
                subtitleEn = "See how minified names (a.a.a) and Base64 literals are decompiled and revealed.",
                badge = "DEOBFUSCATE",
                fileName = "a.smali",
                smaliContent = """
                    .class public final La/a/a;
                    .super Ljava/lang/Object;

                    .field private static final a:Ljava/lang/String; = "TGVhcm5pbmdSZWFzb24tMjAyNg=="

                    .field private static final b:Ljava/lang/String; = "https://api.learningreason.dev/v1/lessons"

                    .method public constructor <init>()V
                        .locals 0
                        invoke-direct {p0}, Ljava/lang/Object;-><init>()V
                        return-void
                    .end method

                    .method public static a()Ljava/lang/String;
                        .locals 4
                        const-string v0, "TGVhcm5pbmdSZWFzb24tMjAyNg=="
                        const/4 v1, 0x0
                        invoke-static {v0, v1}, Landroid/util/Base64;->decode(Ljava/lang/String;I)[B
                        move-result-object v2
                        new-instance v3, Ljava/lang/String;
                        invoke-direct {v3, v2}, Ljava/lang/String;-><init>([B)V
                        return-object v3
                    .end method

                    .method public static b(Ljava/lang/String;)Ljava/lang/String;
                        .locals 2
                        new-instance v0, Ljava/lang/StringBuilder;
                        invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
                        const-string v1, "https://api.learningreason.dev/v1/lessons?topic="
                        invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
                        move-result-object v0
                        invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
                        move-result-object v0
                        invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
                        move-result-object v1
                        return-object v1
                    .end method
                """.trimIndent()
            ),
            category = SampleCategory.SECURITY_OBFUSCATION,
            explanationNy = "Ma app omwe agwiritsa ntchito R8/ProGuard amasinthidwa mayina kukhala 'a', 'b', kapena kusunga mawu mu Base64. JADX ndi Obisika Inspector zimasula zonsezi.",
            explanationEn = "Minified classes rename symbols to 'a' or 'b' and encode literals with Base64. Deobfuscation + Hidden Inspector decode them automatically.",
            javaReference = """
                public final class a {
                    private static final String a = "TGVhcm5pbmdSZWFzb24tMjAyNg==";
                    private static final String b = "https://api.learningreason.dev/v1/lessons";

                    public static String a() {
                        return new String(Base64.decode("TGVhcm5pbmdSZWFzb24tMjAyNg==", 0));
                    }

                    public static String b(String topic) {
                        return "https://api.learningreason.dev/v1/lessons?topic=" + topic;
                    }
                }
            """.trimIndent()
        ),
        LibraryCodeSample(
            sample = StudySample(
                id = "sample_hash",
                titleNy = "Kuyeza Hash ya SHA-256",
                titleEn = "SHA-256 Hash Verification",
                subtitleNy = "Phunzirani momwe Smali imapangira hash ya MessageDigest ndi momwe imayerekezera.",
                subtitleEn = "Learn how Smali invokes MessageDigest SHA-256 and checks digest outputs.",
                badge = "CRYPTO",
                fileName = "AuthVerifier.smali",
                smaliContent = """
                    .class public Lcom/study/AuthVerifier;
                    .super Ljava/lang/Object;

                    .field private final expectedPrefix:Ljava/lang/String;

                    .method public constructor <init>(Ljava/lang/String;)V
                        .locals 0
                        invoke-direct {p0}, Ljava/lang/Object;-><init>()V
                        iput-object p1, p0, Lcom/study/AuthVerifier;->expectedPrefix:Ljava/lang/String;
                        return-void
                    .end method

                    .method public verifyInput(Ljava/lang/String;)Z
                        .locals 5
                        if-nez p1, :cond_non_null
                        const/4 v0, 0x0
                        return v0

                        :cond_non_null
                        const-string v0, "SHA-256"
                        invoke-static {v0}, Ljava/security/MessageDigest;->getInstance(Ljava/lang/String;)Ljava/security/MessageDigest;
                        move-result-object v1
                        invoke-virtual {p1}, Ljava/lang/String;->getBytes()[B
                        move-result-object v2
                        invoke-virtual {v1, v2}, Ljava/security/MessageDigest;->digest([B)[B
                        move-result-object v3
                        array-length v4, v3
                        if-lez v4, :cond_fail
                        iget-object v0, p0, Lcom/study/AuthVerifier;->expectedPrefix:Ljava/lang/String;
                        invoke-virtual {p1, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z
                        move-result v0
                        return v0

                        :cond_fail
                        const/4 v0, 0x0
                        return v0
                    .end method
                """.trimIndent()
            ),
            category = SampleCategory.SECURITY_OBFUSCATION,
            explanationNy = "MessageDigest.getInstance(\"SHA-256\") imapanga hash ya njira imodzi. Mukasinthira ku Java mutha kuwona ndendende momwe input imakonzedwera isanayesedwe.",
            explanationEn = "MessageDigest.getInstance(\"SHA-256\") computes a one-way cryptographic digest; decompiling to Java reveals the exact input validation flow.",
            javaReference = """
                public class AuthVerifier {
                    private final String expectedPrefix;

                    public AuthVerifier(String expectedPrefix) {
                        this.expectedPrefix = expectedPrefix;
                    }

                    public boolean verifyInput(String input) throws Exception {
                        if (input == null) return false;
                        byte[] digest = MessageDigest.getInstance("SHA-256").digest(input.getBytes());
                        return digest.length > 0 && input.startsWith(this.expectedPrefix);
                    }
                }
            """.trimIndent()
        ),
        LibraryCodeSample(
            sample = StudySample(
                id = "sample_reflection",
                titleNy = "Try-Catch & Reflection (Ma Method Mobisika)",
                titleEn = "Try-Catch & Java Reflection",
                subtitleNy = "Onani momwe .catch, Class.forName, ndi getDeclaredMethod zimagwirira ntchito.",
                subtitleEn = "Inspect .catch exception blocks alongside Class.forName and getDeclaredMethod.",
                badge = "REFLECTION",
                fileName = "NetGate.smali",
                smaliContent = """
                    .class public Lcom/study/NetGate;
                    .super Ljava/lang/Object;

                    .method public constructor <init>()V
                        .locals 0
                        invoke-direct {p0}, Ljava/lang/Object;-><init>()V
                        return-void
                    .end method

                    .method public static invokeHidden(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/Object;
                        .locals 4
                        :try_start
                        invoke-static {p0}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;
                        move-result-object v0
                        const/4 v1, 0x0
                        new-array v2, v1, [Ljava/lang/Class;
                        invoke-virtual {v0, p1, v2}, Ljava/lang/Class;->getDeclaredMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;
                        move-result-object v2
                        const/4 v3, 0x1
                        invoke-virtual {v2, v3}, Ljava/lang/reflect/Method;->setAccessible(Z)V
                        new-array v1, v1, [Ljava/lang/Object;
                        const/4 v3, 0x0
                        invoke-virtual {v2, v3, v1}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;
                        move-result-object v0
                        :try_end
                        .catch Ljava/lang/Exception; {:try_start .. :try_end} :catch_ex
                        return-object v0

                        :catch_ex
                        move-exception v0
                        const/4 v1, 0x0
                        return-object v1
                    .end method
                """.trimIndent()
            ),
            category = SampleCategory.OOP_ERRORS,
            explanationNy = "Ma block a :try_start .. :try_end ndi .catch amalowa m'malo mwa try/catch ya Java. move-exception v0 imatenga Exception yomwe yagwidwa.",
            explanationEn = "Labels :try_start / :try_end paired with .catch represent Java try/catch blocks, and move-exception captures the caught Throwable.",
            javaReference = """
                public class NetGate {
                    public static Object invokeHidden(String clsName, String methodName) {
                        try {
                            Class<?> cls = Class.forName(clsName);
                            Method m = cls.getDeclaredMethod(methodName);
                            m.setAccessible(true);
                            return m.invoke(null);
                        } catch (Exception e) {
                            return null;
                        }
                    }
                }
            """.trimIndent()
        )
    )

    val samples: List<StudySample> = libraryItems
        .filter { it.sample.id in setOf("sample_obfuscated", "sample_hash", "sample_reflection") }
        .map { it.sample }
}
