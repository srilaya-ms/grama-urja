const functions = require("firebase-functions");
const admin = require("firebase-admin");
admin.initializeApp();

exports.notifyPowerOn = functions.database
    .ref("/zones/{zoneId}")
    .onUpdate((change, context) => {
        const before = change.before.val();
        const after = change.after.val();

        // Only notify when status changes from OFF to ON
        if (before.status !== "ON" && after.status === "ON") {
            const zoneId = context.params.zoneId;
            const zoneName = zoneId.replace(/_/g, " ");

            const payload = {
                notification: {
                    title: "⚡ Power is Back!",
                    body: `Power is ON in ${zoneName}. Run your pump now!`,
                },
                topic: "power_alerts",
            };

            return admin.messaging().send(payload);
        }
        return null;
    });