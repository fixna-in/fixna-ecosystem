export type NavVisibility = "PUBLIC" | "DISCOVERY" | "AUTHENTICATED" | "AUTHORIZED";

export interface ProductNavigationItem {
  readonly id: string;
  readonly label: string;
  readonly href: string;
  readonly product: string;
  readonly group?: string;
  readonly visibility: NavVisibility;
  readonly requiredRole?: string;
  readonly requiresModuleSession?: boolean;
  readonly order?: number;
  readonly children?: readonly ProductNavigationItem[];
}

export interface NavigationContext {
  readonly isAuthenticated: boolean;
  readonly hasProductAccess: boolean;
  readonly roleCode?: string | null;
  readonly hasModuleSession: boolean;
}

/** Pure navigation filtering according to user authentication and access state. */
export function filterNavigation(
  items: readonly ProductNavigationItem[],
  ctx: NavigationContext,
): ProductNavigationItem[] {
  return items
    .filter((item) => {
      switch (item.visibility) {
        case "PUBLIC":
          return true;
        case "DISCOVERY":
          return true; // every authenticated user gets general product discovery access
        case "AUTHENTICATED":
          return ctx.isAuthenticated;
        case "AUTHORIZED":
          if (item.requiresModuleSession && !ctx.hasModuleSession) return false;
          return ctx.hasProductAccess;
        default:
          return false;
      }
    })
    .map((item) => ({
      ...item,
      children: item.children ? filterNavigation(item.children, ctx) : undefined,
    }));
}
