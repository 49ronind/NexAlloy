package io.github.nexalloy.sysadmindoc.hushfeed.tiktok.login

import io.github.nexalloy.morphe.Fingerprint
import org.luckypray.dexkit.query.enums.StringMatchType

object MandatoryLoginEnableFingerprint : Fingerprint(
    name = "enableForcedLogin",
    returnType = "Z",
    custom = {
        declaredClass { className("MandatoryLoginService", StringMatchType.EndsWith) }
    },
)

object MandatoryLoginShouldShowFingerprint : Fingerprint(
    name = "shouldShowForcedLogin",
    returnType = "Z",
    custom = {
        declaredClass { className("MandatoryLoginService", StringMatchType.EndsWith) }
    },
)
