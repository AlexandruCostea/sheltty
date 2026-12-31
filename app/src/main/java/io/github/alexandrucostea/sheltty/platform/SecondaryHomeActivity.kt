package io.github.alexandrucostea.sheltty.platform

import io.github.alexandrucostea.sheltty.MainActivity

// For `CATEGORY_SECONDARY_HOME`: with `launchMode="singleTop"` Android can run one instance per
// external display alongside [MainActivity] on the handheld screen.
class SecondaryHomeActivity : MainActivity()
