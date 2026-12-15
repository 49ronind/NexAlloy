package io.github.nexalloy.sysadmindoc.hushfeed.tiktok.interaction

import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.Opcode
import io.github.nexalloy.morphe.findClassDirect
import io.github.nexalloy.morphe.findFieldDirect
import io.github.nexalloy.morphe.findMethodDirect
import io.github.nexalloy.morphe.findMethodListDirect
import io.github.nexalloy.morphe.opcodeEnum
import io.github.nexalloy.morphe.opcodes
import org.luckypray.dexkit.DexAccessFlags
import org.luckypray.dexkit.DexKitBridge
import org.luckypray.dexkit.query.enums.StringMatchType
import org.luckypray.dexkit.result.MethodData

object AntiRecordingAddedFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("I"),
    strings = listOf("[onDisplayAdded]"),
    custom = {
        declaredClass { className("ClearModePanelComponent", StringMatchType.EndsWith) }
    },
)

object AntiRecordingRemovedFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("I"),
    strings = listOf("[onDisplayRemoved]"),
    custom = {
        declaredClass { className("ClearModePanelComponent", StringMatchType.EndsWith) }
    },
)

object LongPressRepostGateFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/feed/assem/digg/VideoDiggAssem;",
    returnType = "Z",
    parameters = listOf("Landroid/view/View;"),
    strings = listOf(
        "Long press detected on digg button for aweme: ",
        "long_press_like_panel",
    ),
)

object LongPressQuickShareGateCallerFingerprint : Fingerprint(
    returnType = "Z",
    parameters = emptyList(),
    custom = {
        opcodes(
            Opcode.INVOKE_STATIC, Opcode.MOVE_RESULT, Opcode.CONST_4, Opcode.CONST_4, Opcode.IF_EQ,
            Opcode.INVOKE_STATIC, Opcode.MOVE_RESULT, Opcode.CONST_4, Opcode.IF_NE,
            Opcode.INVOKE_STATIC, Opcode.MOVE_RESULT, Opcode.IF_NEZ, Opcode.CONST_4, Opcode.RETURN,
        )
    },
)

object CircleSearchBlockFingerprint : Fingerprint(
    name = "invoke",
    returnType = "Ljava/lang/Object;",
    parameters = emptyList(),
    strings = listOf("circle_search_block"),
)

private const val VIDEO_DIGG_ASSEM_CLASS = "com.ss.android.ugc.aweme.feed.assem.digg.VideoDiggAssem"

val videoDiggHitTestMethods = findMethodListDirect {
    findMethod {
        matcher {
            declaredClass(VIDEO_DIGG_ASSEM_CLASS)
            returnType = "boolean"
            paramTypes(listOf("float", "float"))
        }
    }.filter {
        (it.accessFlags and (DexAccessFlags.ABSTRACT or DexAccessFlags.NATIVE)) == 0
    }
}

val videoDiggHoldGateMethods = findMethodListDirect {
    val hitTests = findMethod {
        matcher {
            declaredClass(VIDEO_DIGG_ASSEM_CLASS)
            returnType = "boolean"
            paramTypes(listOf("float", "float"))
        }
    }.filter {
        (it.accessFlags and (DexAccessFlags.ABSTRACT or DexAccessFlags.NATIVE)) == 0
    }
    val invokedDescriptors = hitTests
        .flatMap { it.invokes }
        .filter {
            it.className == VIDEO_DIGG_ASSEM_CLASS &&
                it.returnTypeName == "boolean" &&
                it.paramCount == 0
        }
        .map { it.descriptor }
        .toSet()

    if (invokedDescriptors.isEmpty()) {
        emptyList()
    } else {
        findMethod {
            matcher {
                declaredClass(VIDEO_DIGG_ASSEM_CLASS)
                accessFlags(DexAccessFlags.STATIC)
                returnType = "boolean"
                paramCount = 0
            }
        }.filter { it.descriptor in invokedDescriptors }
    }
}

// --- Stop Search Autoplay (HushFeed eac00b4) ---

object SearchAutoplayCheckFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Z", "L"),
    strings = listOf("checkLogic() is not called on main thread"),
)

private fun DexKitBridge.findSearchPlayerController(): MethodData =
    findMethod {
        matcher {
            returnType = "void"
            paramCount = 1
            addInvoke { name = "isEnable"; paramCount = 0; returnType = "boolean" }
            addInvoke { name = "pause"; paramCount = 0; returnType = "void" }
            addInvoke { name = "resume"; paramCount = 0; returnType = "void" }
        }
    }.single { method ->
        method.instructions.firstOrNull()?.opcodeEnum == Opcode.INSTANCE_OF &&
            method.invokes.any { it.name == "isEnable" && it.paramCount == 0 && it.returnTypeName == "boolean" } &&
            method.invokes.any { it.name == "pause" && it.paramCount == 0 && it.returnTypeName == "void" } &&
            method.invokes.any { it.name == "resume" && it.paramCount == 0 && it.returnTypeName == "void" }
    }

val searchPlayerControllerMethod = findMethodDirect {
    findSearchPlayerController()
}

val searchPlayRequestClass = findClassDirect {
    findSearchPlayerController().instructions.first().classRef!!
}

val searchPlayerField = findFieldDirect {
    val controller = findSearchPlayerController()
    val pauseType = controller.instructions.firstNotNullOf { ins ->
        ins.methodRef?.takeIf {
            ins.opcodeEnum == Opcode.INVOKE_INTERFACE &&
                it.name == "pause" &&
                it.paramCount == 0 &&
                it.returnTypeName == "void"
        }?.declaredClassName
    }
    controller.instructions.firstNotNullOf { ins ->
        ins.fieldRef?.takeIf {
            ins.opcodeEnum == Opcode.IGET_OBJECT &&
                it.declaredClassName == controller.declaredClassName &&
                it.className == pauseType
        }
    }
}
