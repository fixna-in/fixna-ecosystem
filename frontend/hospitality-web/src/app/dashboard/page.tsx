'use client';

import { useEffect } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useAuth } from '@/lib/auth-context';
import { PageHeader, LoadingState } from '@fixna/product-ui';

export default function DashboardPage() {
  const router = useRouter();
  const { user, isLoading } = useAuth();

  useEffect(() => {
    if (!isLoading && !user) {
      router.replace('/login');
    }
  }, [isLoading, user, router]);

  const displayName =
    user && (user.firstName || user.lastName)
      ? `${user.firstName ?? ''} ${user.lastName ?? ''}`.trim()
      : user?.email;

  return (
    <div>
        <div className="max-w-5xl mx-auto">
          {isLoading || !user ? (
            <LoadingState label="Loading your workspace" />
          ) : (
            <>
              <PageHeader
                eyebrow="Hospitality operations"
                title={`Welcome${displayName ? `, ${displayName}` : ''}`}
                description="You are signed in to your Fixna Hospitality workspace."
              />

              <div className="grid gap-4 sm:grid-cols-3">
                <article className="bg-surface border border-border rounded-xl p-5">
                  <h2 className="font-semibold text-foreground mb-2">Bookings</h2>
                  <p className="text-sm text-muted-foreground">
                    Track arrivals, departures, and availability from the daily
                    overview. Coming soon.
                  </p>
                </article>
                <article className="bg-surface border border-border rounded-xl p-5">
                  <h2 className="font-semibold text-foreground mb-2">Service</h2>
                  <p className="text-sm text-muted-foreground">
                    Guest requests and staff ownership during shift changes.
                    Coming soon.
                  </p>
                </article>
                <article className="bg-surface border border-border rounded-xl p-5">
                  <h2 className="font-semibold text-foreground mb-2">Operations</h2>
                  <p className="text-sm text-muted-foreground">
                    Inventory, schedules, and daily summaries in one workspace.
                    Coming soon.
                  </p>
                </article>
              </div>
            </>
          )}
        </div>
    </div>
  );
}
