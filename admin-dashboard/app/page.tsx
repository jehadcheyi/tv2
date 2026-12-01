import React from "react";

export default function KurdVisionAdminDashboard() {
  const stats = [
    { label: "Total Channels", value: "144", accent: "#18C6B8" },
    { label: "Online Streams", value: "140", accent: "#2ED573" },
    { label: "Offline Streams", value: "4", accent: "#FF4D6D" },
    { label: "Registered Devices", value: "TV + Mobile", accent: "#8067FF" },
  ];

  return (
    <main style={{ background: "#0B1020", color: "#FFFFFF", minHeight: "100vh", padding: "32px", fontFamily: "sans-serif" }}>
      <header style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "32px" }}>
        <div>
          <h1 style={{ margin: 0, fontSize: "28px" }}>KurdVision TV Admin</h1>
          <p style={{ margin: "4px 0 0", color: "#18C6B8" }}>Broadcast Channels, XMLTV EPG, Users &amp; Stream Health</p>
        </div>
      </header>

      <section style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(200px, 1fr))", gap: "16px", marginBottom: "32px" }}>
        {stats.map((s) => (
          <div key={s.label} style={{ background: "#151D30", border: "1px solid #283556", borderRadius: "16px", padding: "20px" }}>
            <div style={{ color: "#97A4C2", fontSize: "13px" }}>{s.label}</div>
            <div style={{ color: s.accent, fontSize: "28px", fontWeight: 700, marginTop: "8px" }}>{s.value}</div>
          </div>
        ))}
      </section>

      <section style={{ background: "#151D30", border: "1px solid #283556", borderRadius: "16px", padding: "24px" }}>
        <h2 style={{ marginTop: 0 }}>Platform Modules</h2>
        <ul style={{ color: "#E7ECF7", lineHeight: 1.8 }}>
          <li>Channel Management: Add/edit/disable licensed HLS &amp; DASH feeds, upload logos, assign categories.</li>
          <li>EPG Management: Import XMLTV schedules and update live program metadata.</li>
          <li>User &amp; Device Management: Manage accounts, subscriptions, device limits, and suspensions.</li>
          <li>System Monitoring: API rate limiting, stream health probes, and audit logs.</li>
        </ul>
      </section>
    </main>
  );
}
