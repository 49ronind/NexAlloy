package io.github.nexalloy.rushiranpise.morphe.dramabox

import io.github.nexalloy.Patch
import io.github.nexalloy.rushiranpise.morphe.dramabox.ad.AdRemoval
import io.github.nexalloy.rushiranpise.morphe.dramabox.lock.ActivationLockBypass
import io.github.nexalloy.rushiranpise.morphe.dramabox.membership.MembershipUnlock
import io.github.nexalloy.rushiranpise.morphe.dramabox.misc.AllowScreenCapture

val DramaBoxPatches = arrayOf<Patch>(
    ActivationLockBypass,
    MembershipUnlock,
    AdRemoval,
    AllowScreenCapture,
)
