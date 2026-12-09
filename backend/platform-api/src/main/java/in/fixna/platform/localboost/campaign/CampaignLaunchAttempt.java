package in.fixna.platform.localboost.campaign;

import in.fixna.platform.localboost.platform.LaunchReceipt;
import in.fixna.platform.localboost.platform.PlatformException;

/** Outcome of one channel's launch attempt: exactly one side is non-null. */
record CampaignLaunchAttempt(LaunchReceipt receipt, PlatformException failure) {
}
