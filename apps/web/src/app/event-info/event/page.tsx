import type { Metadata } from "next";

import { EventInfoWorkspace } from "@/components/event-info/EventInfoWorkspace";

export const metadata: Metadata = {
  title: "Event Search — WOM Event Info",
};

export default function EventPage() {
  return <EventInfoWorkspace />;
}
