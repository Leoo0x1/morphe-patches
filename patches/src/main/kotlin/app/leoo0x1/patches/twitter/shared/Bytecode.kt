package app.leoo0x1.patches.twitter.shared

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference

/**
 * The method [name] of [classDescriptor] with the given smali [parameterTypes].
 *
 * @throws PatchException If the class or the method does not exist, which means the patch
 * does not support the version of the APK.
 */
internal fun mutableMethod(
    classDescriptor: String,
    name: String,
    vararg parameterTypes: String
): MutableMethod = mutableClassDefBy(classDescriptor).methods.firstOrNull { method ->
    method.name == name &&
        (parameterTypes.isEmpty() || method.parameterTypes.map { it.toString() } == parameterTypes.toList())
} ?: throw PatchException("Could not find $classDescriptor->$name(${parameterTypes.joinToString("")})")

/**
 * The body of the method.
 *
 * @throws PatchException If the method has no body, such as a native or abstract method.
 */
internal val MutableMethod.implementationOrThrow: MutableMethodImplementation
    get() = implementation ?: throw PatchException("The method $definingClass->$name has no body.")

/**
 * Makes a void method return immediately without doing anything. The original body stays as
 * unreachable code, which keeps its labels, try blocks and register frame valid.
 */
internal fun MutableMethod.stubVoid() = addInstructions(0, "return-void")

/**
 * Makes a method with a primitive or object return type return 0 or null. The original body
 * stays as unreachable code, which keeps its labels, try blocks and register frame valid.
 */
internal fun MutableMethod.stubReturnValue() {
    val returnInstruction = if (returnType.startsWith("L") || returnType.startsWith("[")) {
        "return-object v0"
    } else {
        "return v0"
    }

    addInstructions(0, "const/4 v0, 0x0\n$returnInstruction")
}

/** A `const/4` or `const/16` instruction setting [register] to 0 or 1. */
internal fun constLiteral(register: Int, value: Int): String {
    val literal = if (value == 0) "0x0" else "0x1"
    return if (register <= 15) {
        "const/4 v$register, $literal"
    } else {
        "const/16 v$register, $literal"
    }
}

/** The index of the first instruction holding the string [value], or -1 if there is none. */
internal fun MutableMethod.indexOfString(value: String): Int =
    implementationOrThrow.instructions.indexOfFirst { instruction ->
        instruction is ReferenceInstruction &&
            (instruction.reference as? StringReference)?.string == value
    }

/**
 * Replaces the first `const-string` instruction holding [oldValue] with one holding
 * [newValue], keeping the register the original instruction wrote to.
 */
internal fun MutableMethod.replaceConstString(oldValue: String, newValue: String) {
    val index = indexOfString(oldValue)
    if (index < 0) {
        throw PatchException("The method $definingClass->$name has no string \"$oldValue\".")
    }

    val register = getInstruction<OneRegisterInstruction>(index).registerA
    replaceInstruction(index, "const-string v$register, \"$newValue\"")
}

/**
 * The index of the first call to [definingClass]->[name] with the given [parameterTypes],
 * or -1 if the method does not call it.
 */
internal fun MutableMethod.indexOfMethodCall(
    definingClass: String,
    name: String,
    vararg parameterTypes: String
): Int = implementationOrThrow.instructions.indexOfFirst { instruction ->
    if (instruction !is ReferenceInstruction) return@indexOfFirst false

    val reference = instruction.reference as? MethodReference ?: return@indexOfFirst false
    reference.definingClass == definingClass &&
        reference.name == name &&
        reference.parameterTypes.map { it.toString() } == parameterTypes.toList()
}

/**
 * Forces the result of a boolean call in [this] method to [value].
 *
 * The call itself is kept (its side effects, if any, still happen), but the following
 * `move-result` is replaced with the constant. That keeps the surrounding control flow
 * and register frame untouched.
 */
internal fun MutableMethod.forceBooleanCallResult(
    definingClass: String,
    name: String,
    value: Boolean,
    vararg parameterTypes: String
) {
    val callIndex = indexOfMethodCall(definingClass, name, *parameterTypes)
    if (callIndex < 0) {
        throw PatchException("$definingClass->$name is not called by $definingClass->$name.")
    }

    val resultIndex = callIndex + 1
    val resultInstruction = implementationOrThrow.instructions.getOrNull(resultIndex)
    if (resultInstruction == null || resultInstruction.opcode != Opcode.MOVE_RESULT) {
        throw PatchException("The call to $definingClass->$name in $definingClass->$name has no move-result.")
    }

    val register = (resultInstruction as OneRegisterInstruction).registerA
    replaceInstruction(resultIndex, constLiteral(register, if (value) 1 else 0))
}

/**
 * Forces the result of the `FeatureSwitchesRepository.getBoolean` call for [key] in [this]
 * method to false. The lookup is kept, but its `move-result` is replaced with 0, so the
 * server-provided value can no longer enable the gated path.
 */
internal fun MutableMethod.forceFeatureSwitchFalse(key: String) {
    val instructions = implementationOrThrow.instructions
    val keyIndex = indexOfString(key)
    if (keyIndex < 0) {
        throw PatchException("The method $definingClass->$name does not read \"$key\".")
    }

    val callIndex = (keyIndex + 1 until instructions.size).firstOrNull { index ->
        val reference = (instructions[index] as? ReferenceInstruction)?.reference as? MethodReference
        reference?.definingClass == "Lcom/x/featureswitches/FeatureSwitchesRepository;" &&
            reference.name == "getBoolean"
    } ?: throw PatchException("The method $definingClass->$name does not call getBoolean after \"$key\".")

    val resultIndex = callIndex + 1
    val resultInstruction = instructions.getOrNull(resultIndex)
    if (resultInstruction == null || resultInstruction.opcode != Opcode.MOVE_RESULT) {
        throw PatchException("The getBoolean call for \"$key\" in $definingClass->$name has no move-result.")
    }

    val register = (resultInstruction as OneRegisterInstruction).registerA
    replaceInstruction(resultIndex, constLiteral(register, 0))
}

/**
 * Forces the boolean field write `[definingClass]->[name]` in [this] method to always store
 * true. A `const/4`/`const/16` true is inserted right before the `iput-boolean`, writing the
 * same register the original code used for the value.
 */
internal fun MutableMethod.forceBooleanFieldTrue(definingClass: String, name: String) {
    val instructions = implementationOrThrow.instructions
    val writeIndex = instructions.indexOfFirst { instruction ->
        instruction.opcode == Opcode.IPUT_BOOLEAN &&
            (instruction as? ReferenceInstruction)?.reference.let { reference ->
                reference is FieldReference &&
                    reference.definingClass == definingClass &&
                    reference.name == name
            }
    }
    if (writeIndex < 0) {
        throw PatchException("${this.definingClass}->${this.name} does not write $definingClass->$name.")
    }

    val register = getInstruction<OneRegisterInstruction>(writeIndex).registerA
    addInstructions(writeIndex, constLiteral(register, 1))
}
