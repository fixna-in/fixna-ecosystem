import { z } from "zod";
import { API_BASE, apiClient } from "./api-client";
import { createCentralAuthClient } from "./sso";

/**
 * Fully-central auth (CENTRAL_AUTH_PROGRESS.md Chunk 6): login/signup go to
 * /api/v1/platform/auth/** via @fixna/auth-client and set the FIXNA_SESSION
 * cookie server-side; there are no module tokens to return or store.
 * (The client-portal flow in portal-api.ts is separate until Chunk 7.)
 */

export const LoginSchema = z.object({
  email: z.string().email(),
  password: z.string().min(1),
});

export type LoginInput = z.infer<typeof LoginSchema>;

export const RegisterSchema = z.object({
  email: z.string().email(),
  password: z.string().min(8).max(100),
  firstName: z.string().max(100).optional(),
  lastName: z.string().max(100).optional(),
  tenantName: z.string().min(1).max(200),
});

export type RegisterInput = z.infer<typeof RegisterSchema>;

export interface Me {
  id: string;
  email: string;
  firstName: string | null;
  lastName: string | null;
}

export async function login(input: { email: string; password: string }): Promise<void> {
  await createCentralAuthClient(API_BASE).login(input.email, input.password);
}

export async function register(input: RegisterInput): Promise<void> {
  const name = [input.firstName, input.lastName].filter(Boolean).join(" ") || "User";
  const authClient = createCentralAuthClient(API_BASE);
  await authClient.signup(name, input.email, input.password);
  try {
    await authClient.createTenant(input.tenantName, "CONSULTING");
  } catch {
    /* tenant may already exist */
  }
}

export async function me(): Promise<Me> {
  const { data } = await apiClient.get("/me");
  const parsed = z
    .object({
      id: z.string(),
      email: z.string(),
      firstName: z.string().nullable().nullish(),
      lastName: z.string().nullable().nullish(),
    })
    .parse(data);
  return {
    id: parsed.id,
    email: parsed.email,
    firstName: parsed.firstName ?? null,
    lastName: parsed.lastName ?? null,
  };
}
