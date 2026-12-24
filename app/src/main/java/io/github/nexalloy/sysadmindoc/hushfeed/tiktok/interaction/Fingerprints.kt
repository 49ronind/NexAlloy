package io.github.nexalloy.sysadmindoc.hushfeed.tiktok.interaction

import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.Opcode
import io.github.nexalloy.morphe.findMethodDirect
import io.github.nexalloy.morphe.findMethodListDirect
import io.github.nexalloy.morphe.opcodeEnum
import io.github.nexalloy.morphe.opcodes
import org.luckypray.dexkit.DexAccessFlags
import org.luckypray.dexkit.query.enums.StringMatchType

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

private const val IM_SHARE_SERVICE =
    "com.ss.android.ugc.aweme.im.sharepanel.impl.service.IMShareService"

val longPressQuickShareGateMethod = findMethodDirect {
    val callers = LongPressQuickShareGateCallerFingerprint.matchAll()
    check(callers.size == 1) {
        "Long press quick share: expected 1 gate caller, found ${callers.size}"
    }
    val caller = callers.single().method
    val imShareExists = findClass {
        matcher { className(IM_SHARE_SERVICE) }
    }.isNotEmpty()
    check(!imShareExists || caller.declaredClassName == IM_SHARE_SERVICE) {
        "Long press quick share: caller moved to ${caller.declaredClassName} while $IM_SHARE_SERVICE exists"
    }
    val gate = caller.instructions
        .filter { it.opcodeEnum == Opcode.INVOKE_STATIC || it.opcodeEnum == Opcode.INVOKE_STATIC_RANGE }
        .mapNotNull { it.methodRef }
        .filter { it.returnTypeName == "int" && it.paramCount == 0 }
        .distinctBy { it.descriptor }
        .single()
    val refs = gate.invokes
    val readsLazyValue = refs.any {
        it.name == "getValue" && it.returnTypeName == "java.lang.Object" && it.paramCount == 0
    }
    val unwrapsInt = refs.any {
        it.className == "java.lang.Number" && it.name == "intValue" && it.returnTypeName == "int"
    }
    check(readsLazyValue && unwrapsInt) {
        "Long press quick share: ${gate.descriptor} does not read a lazy int"
    }
    gate
}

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

// HushFeed #782/#330 (b12727cd): Prevent duplicate held-video option dialogs on the same screen.
private val HOLD_MENU_PARAMS = listOf(
    "androidx.fragment.app.Fragment",
    "android.content.Context",
    "com.ss.android.ugc.aweme.feed.model.Aweme",
    "java.lang.String",
)

val holdMenuShowMethod = findMethodDirect {
    val serviceMethod = findMethod {
        matcher {
            declaredClass("com.ss.android.ugc.aweme.services.BusinessComponentServiceImpl")
            name = "newOptionsDialog"
            returnType = "android.app.Dialog"
            paramTypes(HOLD_MENU_PARAMS)
        }
    }.single()
    val menuClassName = serviceMethod.instructions
        .filter { it.opcodeEnum == Opcode.INVOKE_STATIC || it.opcodeEnum == Opcode.INVOKE_STATIC_RANGE }
        .mapNotNull { it.methodRef }
        .filter { it.paramTypeNames == HOLD_MENU_PARAMS }
        .distinctBy { "${it.className}.${it.name}${it.methodSign}" }
        .single()
        .returnTypeName
    findMethod {
        matcher {
            declaredClass(menuClassName)
            name = "show"
            returnType = "void"
            paramCount = 0
        }
    }.filter {
        (it.accessFlags and (DexAccessFlags.ABSTRACT or DexAccessFlags.NATIVE)) == 0
    }.single()
}
