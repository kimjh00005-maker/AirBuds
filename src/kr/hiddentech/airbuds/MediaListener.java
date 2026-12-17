package kr.hiddentech.airbuds;
import android.service.notification.NotificationListenerService;

// Exists only so the user can grant notification access. That access lets AirBuds see and control
// media sessions (pause/resume) from its own process.
// Notifications themselves are ignored.
public final class MediaListener extends NotificationListenerService{}
