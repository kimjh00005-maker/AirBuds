package kr.hiddentech.airbuds;

/** Never undo a separate-sound configuration that we did not enable. */
final class SeparateSound {
    interface Device {
        String speakerApp();
        boolean enabled() throws Exception;
        void enable(boolean enabled) throws Exception;
    }
    private final Device device;
    private String changedApp;
    SeparateSound(Device device) { this.device=device; }
    boolean ownsChange(){ return changedApp!=null; }

    boolean take() throws Exception {
        String app=device.speakerApp();
        if(changedApp!=null || app==null || app.isEmpty() || device.enabled()) return false;
        device.enable(true);
        changedApp=app;
        return true;
    }

    boolean restore() throws Exception {
        if(changedApp==null) return false;
        if(!changedApp.equals(device.speakerApp()) || !device.enabled()){
            changedApp=null;  // target changed, or the user already turned it off
            return false;
        }
        device.enable(false);
        changedApp=null;
        return true;
    }
}
