package io.github.alexandrucostea.sheltty.state

import io.github.alexandrucostea.sheltty.data.usage.ScreenTimeRepository

fun ScreenTimeRepository.openAccessSettingsOrNotify(noticeBus: NoticeBus): Boolean =
    openAccessSettings().also { opened ->
        if (!opened) {
            noticeBus.post(Notice(UserMessage.CouldNotOpenSettings, NoticeKind.ERROR))
        }
    }
