import { EventInfoLayout } from "./EventInfoLayout";
import { PLACEHOLDER_ROUTES } from "./nav-config";
import { PlaceholderNotice } from "./PlaceholderNotice";

/** Renders a marked placeholder page for a route that is not implemented. */
export function PlaceholderScreen({ route, section }: { route: string; section: string }) {
  const config = PLACEHOLDER_ROUTES[route];

  if (!config) {
    return null;
  }

  return (
    <EventInfoLayout breadcrumb={`${section} / ${config.title}`} title={config.title}>
      <PlaceholderNotice note={config.note} title={config.title} />
    </EventInfoLayout>
  );
}
