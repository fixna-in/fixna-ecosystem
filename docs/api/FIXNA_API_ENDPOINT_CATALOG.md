# Fixna API Endpoint Catalog (Phase B — generated from code)

> **Status:** PROPOSED catalog — every active endpoint grouped by product, extracted independently from all 50 *Controller.java files at HEAD 983abb1 (audit §8). This is the living inventory the Phase D regeneration must reproduce; if code and this catalog disagree, code wins and the catalog is regenerated.

| Method | Path | Controller | Proposed tag (Phase B) | Auth (SecurityConfig) | Tag today | In attached spec | Duplicate status | Proposed action |
|---|---|---|---|---|---|---|---|---|
| POST | `/api/v1/consulting/ai/clients/{id}/summarize` | AiAssistantController | Consulting - AI Assistance | authenticated | ai | yes | Unique | Keep |
| POST | `/api/v1/consulting/ai/meetings/suggest-agenda` | AiAssistantController | Consulting - AI Assistance | authenticated | ai | yes | Unique | Keep |
| POST | `/api/v1/consulting/ai/proposals/suggest` | AiAssistantController | Consulting - AI Assistance | authenticated | ai | yes | Unique | Keep |
| POST | `/api/v1/consulting/ai/website/suggest-copy` | AiAssistantController | Consulting - AI Assistance | authenticated | ai | yes | Unique | Keep |
| POST | `/api/v1/consulting/auth/login` | AuthController | Consulting - Authentication (legacy) | public | auth | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/consulting/auth/logout` | AuthController | Consulting - Authentication (legacy) | authenticated | auth | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/consulting/auth/refresh` | AuthController | Consulting - Authentication (legacy) | public | auth | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/consulting/auth/register` | AuthController | Consulting - Authentication (legacy) | public | auth | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| GET | `/api/v1/consulting/clients` | ClientController | Consulting - Clients | authenticated | clients | yes | Unique | Keep |
| POST | `/api/v1/consulting/clients` | ClientController | Consulting - Clients | authenticated | clients | yes | Unique | Keep |
| GET | `/api/v1/consulting/clients/{clientId}/engagements` | EngagementController | Consulting - Engagements | authenticated | engagements | yes | Unique | Keep |
| POST | `/api/v1/consulting/clients/{clientId}/engagements` | EngagementController | Consulting - Engagements | authenticated | engagements | yes | Unique | Keep |
| GET | `/api/v1/consulting/clients/{id}` | ClientController | Consulting - Clients | authenticated | clients | yes | Unique | Keep |
| PUT | `/api/v1/consulting/clients/{id}` | ClientController | Consulting - Clients | authenticated | clients | yes | Unique | Keep |
| GET | `/api/v1/consulting/clients/{id}/contacts` | ClientController | Consulting - Clients | authenticated | clients | yes | Unique | Keep |
| POST | `/api/v1/consulting/clients/{id}/contacts` | ClientController | Consulting - Clients | authenticated | clients | yes | Unique | Keep |
| GET | `/api/v1/consulting/clients/{id}/portal-memberships` | ClientController | Consulting - Clients | authenticated | clients | yes | Unique | Keep |
| POST | `/api/v1/consulting/clients/{id}/portal-memberships` | ClientController | Consulting - Clients | authenticated | clients | yes | Unique | Keep |
| GET | `/api/v1/consulting/engagements/{id}` | EngagementController | Consulting - Engagements | authenticated | engagements | yes | Unique | Keep |
| PUT | `/api/v1/consulting/engagements/{id}` | EngagementController | Consulting - Engagements | authenticated | engagements | yes | Unique | Keep |
| POST | `/api/v1/consulting/engagements/{id}/transition` | EngagementController | Consulting - Engagements | authenticated | engagements | yes | Unique | Keep |
| GET | `/api/v1/consulting/health` | HealthController | System - Health/Readiness (dup) | authenticated | *(none)* | yes | Duplicate of shared health | Deprecate dup after probe check |
| GET | `/api/v1/consulting/health/ready` | ReadinessController | System - Health/Readiness (dup) | authenticated | *(none)* | yes | Duplicate of shared health | Deprecate dup after probe check |
| GET | `/api/v1/consulting/invoices` | InvoiceController | Consulting - Invoices | authenticated | invoices | yes | Unique | Keep |
| POST | `/api/v1/consulting/invoices` | InvoiceController | Consulting - Invoices | authenticated | invoices | yes | Unique | Keep |
| GET | `/api/v1/consulting/invoices/{id}` | InvoiceController | Consulting - Invoices | authenticated | invoices | yes | Unique | Keep |
| PUT | `/api/v1/consulting/invoices/{id}` | InvoiceController | Consulting - Invoices | authenticated | invoices | yes | Unique | Keep |
| POST | `/api/v1/consulting/invoices/{id}/cancel` | InvoiceController | Consulting - Invoices | authenticated | invoices | yes | Unique | Keep |
| POST | `/api/v1/consulting/invoices/{id}/lines` | InvoiceController | Consulting - Invoices | authenticated | invoices | yes | Unique | Keep |
| DELETE | `/api/v1/consulting/invoices/{id}/lines/{lineId}` | InvoiceController | Consulting - Invoices | authenticated | invoices | yes | Unique | Keep |
| GET | `/api/v1/consulting/invoices/{id}/payments` | InvoiceController | Consulting - Invoices | authenticated | invoices | yes | Unique | Keep |
| POST | `/api/v1/consulting/invoices/{id}/payments` | InvoiceController | Consulting - Invoices | authenticated | invoices | yes | Unique | Keep |
| POST | `/api/v1/consulting/invoices/{id}/send` | InvoiceController | Consulting - Invoices | authenticated | invoices | yes | Unique | Keep |
| GET | `/api/v1/consulting/meetings` | MeetingController | Consulting - Meetings | authenticated | meetings | yes | Unique | Keep |
| POST | `/api/v1/consulting/meetings` | MeetingController | Consulting - Meetings | authenticated | meetings | yes | Unique | Keep |
| GET | `/api/v1/consulting/meetings/{id}` | MeetingController | Consulting - Meetings | authenticated | meetings | yes | Unique | Keep |
| PUT | `/api/v1/consulting/meetings/{id}` | MeetingController | Consulting - Meetings | authenticated | meetings | yes | Unique | Keep |
| POST | `/api/v1/consulting/meetings/{id}/transition` | MeetingController | Consulting - Meetings | authenticated | meetings | yes | Unique | Keep |
| POST | `/api/v1/consulting/milestones/{id}/transition` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| POST | `/api/v1/consulting/portal/auth/login` | PortalAuthController | Consulting - Client Portal (auth) | public | portal-auth | yes | Duplicate auth impl | Investigate (Phase B); keep |
| GET | `/api/v1/consulting/portal/invoices` | PortalController | Consulting - Client Portal | authenticated | portal | yes | Unique | Keep |
| GET | `/api/v1/consulting/portal/invoices/{id}` | PortalController | Consulting - Client Portal | authenticated | portal | yes | Unique | Keep |
| GET | `/api/v1/consulting/portal/me` | PortalController | Consulting - Client Portal | authenticated | portal | yes | Unique | Keep |
| GET | `/api/v1/consulting/portal/meetings` | PortalController | Consulting - Client Portal | authenticated | portal | yes | Unique | Keep |
| GET | `/api/v1/consulting/portal/projects` | PortalController | Consulting - Client Portal | authenticated | portal | yes | Unique | Keep |
| GET | `/api/v1/consulting/portal/proposals` | PortalController | Consulting - Client Portal | authenticated | portal | yes | Unique | Keep |
| GET | `/api/v1/consulting/portal/proposals/{id}` | PortalController | Consulting - Client Portal | authenticated | portal | yes | Unique | Keep |
| POST | `/api/v1/consulting/portal/proposals/{id}/approve` | PortalController | Consulting - Client Portal | authenticated | portal | yes | Unique | Keep |
| POST | `/api/v1/consulting/portal/proposals/{id}/reject` | PortalController | Consulting - Client Portal | authenticated | portal | yes | Unique | Keep |
| GET | `/api/v1/consulting/profile` | ProfileController | Consulting - Profile | authenticated | profile | yes | Unique | Keep |
| PUT | `/api/v1/consulting/profile` | ProfileController | Consulting - Profile | authenticated | profile | yes | Unique | Keep |
| GET | `/api/v1/consulting/projects` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| POST | `/api/v1/consulting/projects` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| GET | `/api/v1/consulting/projects/{id}` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| PUT | `/api/v1/consulting/projects/{id}` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| GET | `/api/v1/consulting/projects/{id}/milestones` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| POST | `/api/v1/consulting/projects/{id}/milestones` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| GET | `/api/v1/consulting/projects/{id}/tasks` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| POST | `/api/v1/consulting/projects/{id}/tasks` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| POST | `/api/v1/consulting/projects/{id}/transition` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| GET | `/api/v1/consulting/proposals` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| POST | `/api/v1/consulting/proposals` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| GET | `/api/v1/consulting/proposals/{id}` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| PUT | `/api/v1/consulting/proposals/{id}` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| POST | `/api/v1/consulting/proposals/{id}/approve` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| POST | `/api/v1/consulting/proposals/{id}/cancel` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| POST | `/api/v1/consulting/proposals/{id}/items` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| DELETE | `/api/v1/consulting/proposals/{id}/items/{itemId}` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| PUT | `/api/v1/consulting/proposals/{id}/items/{itemId}` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| POST | `/api/v1/consulting/proposals/{id}/reject` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| POST | `/api/v1/consulting/proposals/{id}/send` | ProposalController | Consulting - Proposals | authenticated | proposals | yes | Unique | Keep |
| GET | `/api/v1/consulting/public/sites/{slug}` | PublicWebsiteController | Consulting - Client Portal (public) | public | public-website | yes | Unique | Keep |
| GET | `/api/v1/consulting/services` | ServiceCatalogController | Consulting - Services | authenticated | services | yes | Unique | Keep |
| POST | `/api/v1/consulting/services` | ServiceCatalogController | Consulting - Services | authenticated | services | yes | Unique | Keep |
| GET | `/api/v1/consulting/services/{id}` | ServiceCatalogController | Consulting - Services | authenticated | services | yes | Unique | Keep |
| PUT | `/api/v1/consulting/services/{id}` | ServiceCatalogController | Consulting - Services | authenticated | services | yes | Unique | Keep |
| PUT | `/api/v1/consulting/tasks/{id}` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| POST | `/api/v1/consulting/tasks/{id}/transition` | ProjectController | Consulting - Projects | authenticated | projects | yes | Unique | Keep |
| GET | `/api/v1/consulting/testimonials` | TestimonialController | Consulting - Testimonials | authenticated | testimonials | yes | Unique | Keep |
| POST | `/api/v1/consulting/testimonials` | TestimonialController | Consulting - Testimonials | authenticated | testimonials | yes | Unique | Keep |
| DELETE | `/api/v1/consulting/testimonials/{id}` | TestimonialController | Consulting - Testimonials | authenticated | testimonials | yes | Unique | Keep |
| GET | `/api/v1/consulting/testimonials/{id}` | TestimonialController | Consulting - Testimonials | authenticated | testimonials | yes | Unique | Keep |
| PUT | `/api/v1/consulting/testimonials/{id}` | TestimonialController | Consulting - Testimonials | authenticated | testimonials | yes | Unique | Keep |
| POST | `/api/v1/hospitality/auth/login` | AuthController | Hospitality - Authentication (legacy) | public | Authentication | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/hospitality/auth/refresh` | AuthController | Hospitality - Authentication (legacy) | public | Authentication | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/hospitality/auth/register` | AuthController | Hospitality - Authentication (legacy) | public | Authentication | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| GET | `/api/v1/hospitality/me` | MeController | Hospitality - Authentication (legacy) | authenticated | Authentication | yes | Unique | Keep |
| POST | `/api/v1/invoice-assistant/auth/login` | AuthController | Invoice Assistant - Authentication (legacy) | public | Authentication | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/invoice-assistant/auth/refresh` | AuthController | Invoice Assistant - Authentication (legacy) | public | Authentication | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/invoice-assistant/auth/register` | AuthController | Invoice Assistant - Authentication (legacy) | public | Authentication | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| GET | `/api/v1/invoice-assistant/invoice-documents` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| POST | `/api/v1/invoice-assistant/invoice-documents` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| DELETE | `/api/v1/invoice-assistant/invoice-documents/{documentId}` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| GET | `/api/v1/invoice-assistant/invoice-documents/{documentId}` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| POST | `/api/v1/invoice-assistant/invoice-documents/{documentId}/approve` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| GET | `/api/v1/invoice-assistant/invoice-documents/{documentId}/content` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| POST | `/api/v1/invoice-assistant/invoice-documents/{documentId}/download-url` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| GET | `/api/v1/invoice-assistant/invoice-documents/{documentId}/export` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| POST | `/api/v1/invoice-assistant/invoice-documents/{documentId}/extract` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| GET | `/api/v1/invoice-assistant/invoice-documents/{documentId}/extraction` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| POST | `/api/v1/invoice-assistant/invoice-documents/{documentId}/fields/{fieldId}/confirm` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| POST | `/api/v1/invoice-assistant/invoice-documents/{documentId}/post` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| POST | `/api/v1/invoice-assistant/invoice-documents/{documentId}/reject` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| GET | `/api/v1/invoice-assistant/invoice-extractions/search` | InvoiceDocumentController | Invoice Assistant - Invoice Documents | authenticated | invoice-documents | yes | Unique | Keep |
| GET | `/api/v1/invoice-assistant/invoice-jobs/{jobId}` | InvoiceDocumentJobController | Invoice Assistant - Invoice Jobs | authenticated | invoice-jobs | yes | Unique | Keep |
| GET | `/api/v1/invoice-assistant/me` | MeController | Invoice Assistant - Authentication (legacy) | authenticated | *(none)* | yes | Unique | Keep |
| GET | `/api/v1/localboost/admin/audit` | AuditController | LocalBoost - Audit | authenticated | audit | yes | Unique | Keep |
| GET | `/api/v1/localboost/admin/tenants` | AdminController | LocalBoost - Platform Administration (module) | authenticated | admin | yes | Unique | Keep |
| GET | `/api/v1/localboost/admin/tenants/{tenantId}/members` | AdminController | LocalBoost - Platform Administration (module) | authenticated | admin | yes | Unique | Keep |
| PUT | `/api/v1/localboost/admin/tenants/{tenantId}/plan` | AdminController | LocalBoost - Platform Administration (module) | authenticated | admin | yes | Unique | Keep |
| POST | `/api/v1/localboost/ai/recommendations` | AiController | LocalBoost - AI Assistance | authenticated | ai | yes | Unique | Keep |
| GET | `/api/v1/localboost/analytics/campaigns/{campaignId}` | AnalyticsController | LocalBoost - Analytics | authenticated | analytics | yes | Unique | Keep |
| POST | `/api/v1/localboost/analytics/campaigns/{campaignId}/metrics` | AnalyticsController | LocalBoost - Analytics | authenticated | analytics | yes | Unique | Keep |
| GET | `/api/v1/localboost/analytics/dashboard` | AnalyticsController | LocalBoost - Analytics | authenticated | analytics | yes | Unique | Keep |
| POST | `/api/v1/localboost/analytics/demo-seed` | AnalyticsController | LocalBoost - Analytics | authenticated | analytics | yes | Unique | Keep |
| GET | `/api/v1/localboost/audit` | AuditController | LocalBoost - Audit | authenticated | audit | yes | Unique | Keep |
| POST | `/api/v1/localboost/auth/login` | AuthController | LocalBoost - Authentication (legacy) | public | auth | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/localboost/auth/logout` | AuthController | LocalBoost - Authentication (legacy) | authenticated | auth | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/localboost/auth/refresh` | AuthController | LocalBoost - Authentication (legacy) | public | auth | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/localboost/auth/register` | AuthController | LocalBoost - Authentication (legacy) | public | auth | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/localboost/billing/webhooks/razorpay` | RazorpayWebhookController | LocalBoost - Integrations - Razorpay Webhooks | public | billing-webhooks | yes | Unique | Keep |
| GET | `/api/v1/localboost/businesses` | BusinessController | LocalBoost - Businesses | authenticated | businesses | yes | Unique | Keep |
| POST | `/api/v1/localboost/businesses` | BusinessController | LocalBoost - Businesses | authenticated | businesses | yes | Unique | Keep |
| POST | `/api/v1/localboost/businesses/{businessId}/leads` | LeadController | LocalBoost - Leads | authenticated | leads | yes | Unique | Keep |
| DELETE | `/api/v1/localboost/businesses/{id}` | BusinessController | LocalBoost - Businesses | authenticated | businesses | yes | Unique | Keep |
| GET | `/api/v1/localboost/businesses/{id}` | BusinessController | LocalBoost - Businesses | authenticated | businesses | yes | Unique | Keep |
| PUT | `/api/v1/localboost/businesses/{id}` | BusinessController | LocalBoost - Businesses | authenticated | businesses | yes | Unique | Keep |
| GET | `/api/v1/localboost/businesses/{id}/locations` | BusinessController | LocalBoost - Businesses | authenticated | businesses | yes | Unique | Keep |
| POST | `/api/v1/localboost/businesses/{id}/locations` | BusinessController | LocalBoost - Businesses | authenticated | businesses | yes | Unique | Keep |
| GET | `/api/v1/localboost/campaigns` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| POST | `/api/v1/localboost/campaigns` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| GET | `/api/v1/localboost/campaigns/{campaignId}/audiences` | AudienceController | LocalBoost - Audiences | authenticated | audiences | yes | Unique | Keep |
| POST | `/api/v1/localboost/campaigns/{campaignId}/audiences` | AudienceController | LocalBoost - Audiences | authenticated | audiences | yes | Unique | Keep |
| DELETE | `/api/v1/localboost/campaigns/{campaignId}/audiences/{audienceId}` | AudienceController | LocalBoost - Audiences | authenticated | audiences | yes | Unique | Keep |
| PUT | `/api/v1/localboost/campaigns/{campaignId}/audiences/{audienceId}` | AudienceController | LocalBoost - Audiences | authenticated | audiences | yes | Unique | Keep |
| GET | `/api/v1/localboost/campaigns/{campaignId}/creatives` | CreativeController | LocalBoost - Creatives | authenticated | creatives | yes | Unique | Keep |
| POST | `/api/v1/localboost/campaigns/{campaignId}/creatives` | CreativeController | LocalBoost - Creatives | authenticated | creatives | yes | Unique | Keep |
| DELETE | `/api/v1/localboost/campaigns/{campaignId}/creatives/{creativeId}` | CreativeController | LocalBoost - Creatives | authenticated | creatives | yes | Unique | Keep |
| PUT | `/api/v1/localboost/campaigns/{campaignId}/creatives/{creativeId}` | CreativeController | LocalBoost - Creatives | authenticated | creatives | yes | Unique | Keep |
| GET | `/api/v1/localboost/campaigns/{campaignId}/geo-targets` | GeoTargetController | LocalBoost - Geo Targeting | authenticated | geo-targets | yes | Unique | Keep |
| POST | `/api/v1/localboost/campaigns/{campaignId}/geo-targets` | GeoTargetController | LocalBoost - Geo Targeting | authenticated | geo-targets | yes | Unique | Keep |
| DELETE | `/api/v1/localboost/campaigns/{campaignId}/geo-targets/{targetId}` | GeoTargetController | LocalBoost - Geo Targeting | authenticated | geo-targets | yes | Unique | Keep |
| PUT | `/api/v1/localboost/campaigns/{campaignId}/geo-targets/{targetId}` | GeoTargetController | LocalBoost - Geo Targeting | authenticated | geo-targets | yes | Unique | Keep |
| DELETE | `/api/v1/localboost/campaigns/{id}` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| GET | `/api/v1/localboost/campaigns/{id}` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| PUT | `/api/v1/localboost/campaigns/{id}` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| GET | `/api/v1/localboost/campaigns/{id}/channels` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| PUT | `/api/v1/localboost/campaigns/{id}/channels` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| POST | `/api/v1/localboost/campaigns/{id}/execute-launch` | CampaignLaunchController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| POST | `/api/v1/localboost/campaigns/{id}/launch` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| GET | `/api/v1/localboost/campaigns/{id}/offers` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| POST | `/api/v1/localboost/campaigns/{id}/offers` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| POST | `/api/v1/localboost/campaigns/{id}/transitions` | CampaignController | LocalBoost - Campaigns | authenticated | campaigns | yes | Unique | Keep |
| GET | `/api/v1/localboost/health` | HealthController | System - Health/Readiness (dup) | authenticated | *(none)* | yes | Duplicate of shared health | Deprecate dup after probe check |
| GET | `/api/v1/localboost/health/ready` | ReadinessController | System - Health/Readiness (dup) | authenticated | *(none)* | yes | Duplicate of shared health | Deprecate dup after probe check |
| GET | `/api/v1/localboost/leads` | LeadController | LocalBoost - Leads | authenticated | leads | yes | Unique | Keep |
| DELETE | `/api/v1/localboost/leads/{id}` | LeadController | LocalBoost - Leads | authenticated | leads | yes | Unique | Keep |
| GET | `/api/v1/localboost/leads/{id}` | LeadController | LocalBoost - Leads | authenticated | leads | yes | Unique | Keep |
| PATCH | `/api/v1/localboost/leads/{id}/status` | LeadController | LocalBoost - Leads | authenticated | leads | yes | Unique | Keep |
| GET | `/api/v1/localboost/platform-connections` | PlatformConnectionController | LocalBoost - Advertising Connections | authenticated | platform-connections | yes | Unique | Keep |
| POST | `/api/v1/localboost/platform-connections` | PlatformConnectionController | LocalBoost - Advertising Connections | authenticated | platform-connections | yes | Unique | Keep |
| DELETE | `/api/v1/localboost/platform-connections/{platform}` | PlatformConnectionController | LocalBoost - Advertising Connections | authenticated | platform-connections | yes | Unique | Keep |
| GET | `/api/v1/localboost/subscriptions/current` | BillingController | LocalBoost - Subscriptions | authenticated | subscriptions | yes | Unique | Keep |
| POST | `/api/v1/localboost/tenants` | TenantController | LocalBoost - Tenants (module) | authenticated | tenants | yes | Unique | Keep |
| GET | `/api/v1/localboost/tenants/current` | TenantController | LocalBoost - Tenants (module) | authenticated | tenants | yes | Unique | Keep |
| GET | `/api/v1/localboost/tenants/current/members` | TenantController | LocalBoost - Tenants (module) | authenticated | tenants | yes | Unique | Keep |
| DELETE | `/api/v1/localboost/tenants/current/members/{userId}` | TenantController | LocalBoost - Tenants (module) | authenticated | tenants | yes | Unique | Keep |
| POST | `/api/v1/contact` | ContactController | Platform - Contact | public | *(none)* | yes | Unique | Keep |
| GET | `/api/v1/platform/access` | CentralTenantController | Platform - Tenants/Invitations/Entitlements | authenticated | *(none)* | **no — stale** | Unique | Fix or deprecate (weak branch) |
| POST | `/api/v1/platform/auth/google` | CentralAuthController | Platform - Authentication | public | *(none)* | **no — stale** | Canonical central | Keep |
| POST | `/api/v1/platform/auth/legacy/signup` | AuthController | Platform - Authentication (legacy) | authenticated | *(none)* | **no — stale** | Duplicate (legacy twin) | Deprecate legacy twin |
| POST | `/api/v1/platform/auth/login` | CentralAuthController | Platform - Authentication | public | *(none)* | **no — stale** | Canonical central | Keep |
| POST | `/api/v1/platform/auth/logout` | CentralAuthController | Platform - Authentication | authenticated | *(none)* | **no — stale** | Canonical central | Keep |
| POST | `/api/v1/platform/auth/logout-all` | CentralAuthController | Platform - Authentication | authenticated | *(none)* | **no — stale** | Canonical central | Keep |
| GET | `/api/v1/platform/auth/me` | CentralAuthController | Platform - Authentication | authenticated | *(none)* | **no — stale** | Canonical central | Keep |
| POST | `/api/v1/platform/auth/platform/login` | AuthController | Platform - Authentication (legacy) | public | *(none)* | yes | Duplicate (legacy twin) | Deprecate legacy twin |
| GET | `/api/v1/platform/auth/sessions` | CentralAuthController | Platform - Authentication | authenticated | *(none)* | **no — stale** | Canonical central | Keep |
| POST | `/api/v1/platform/auth/sessions/revoke` | CentralAuthController | Platform - Authentication | authenticated | *(none)* | **no — stale** | Canonical central | Keep |
| POST | `/api/v1/platform/auth/signup` | CentralAuthController | Platform - Authentication | public | *(none)* | path yes, **wrong contract** | Canonical central | Keep canonical; regenerate docs |
| POST | `/api/v1/platform/entitlements` | CentralTenantController | Platform - Tenants/Invitations/Entitlements | authenticated | *(none)* | **no — stale** | Unique | Keep |
| POST | `/api/v1/platform/invitations` | CentralTenantController | Platform - Tenants/Invitations/Entitlements | authenticated | *(none)* | **no — stale** | Unique | Keep |
| POST | `/api/v1/platform/invitations/accept` | CentralTenantController | Platform - Tenants/Invitations/Entitlements | authenticated | *(none)* | **no — stale** | Unique | Keep |
| POST | `/api/v1/platform/product-access-requests` | ProductAccessRequestController | Platform - Products/Product Access | authenticated | *(none)* | **no — stale** | Unique | Keep |
| GET | `/api/v1/platform/product-access-requests/{requestId}` | ProductAccessRequestController | Platform - Products/Product Access | authenticated | *(none)* | **no — stale** | Unique | Keep |
| GET | `/api/v1/platform/products` | ProductDiscoveryController | Platform - Products/Product Access | public | *(none)* | **no — stale** | Unique | Keep |
| GET | `/api/v1/platform/products/{productCode}` | ProductDiscoveryController | Platform - Products/Product Access | public | *(none)* | **no — stale** | Unique | Keep |
| GET | `/api/v1/platform/products/{productCode}/access` | ProductDiscoveryController | Platform - Products/Product Access | authenticated | *(none)* | **no — stale** | Unique | Keep |
| POST | `/api/v1/platform/tenants` | CentralTenantController | Platform - Tenants/Invitations/Entitlements | authenticated | *(none)* | **no — stale** | Unique | Keep |
| GET | `/api/v1/health` | HealthController | System - Health/Readiness | public | *(none)* | yes | Unique | Keep |
| GET | `/api/v1/health/ready` | HealthController | System - Health/Readiness | public | *(none)* | yes | Unique | Keep |
| POST | `/api/v1/website-audit/auth/login` | AuthController | Website Audit - Authentication (legacy) | public | Authentication | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/website-audit/auth/refresh` | AuthController | Website Audit - Authentication (legacy) | public | Authentication | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| POST | `/api/v1/website-audit/auth/register` | AuthController | Website Audit - Authentication (legacy) | public | Authentication | yes | Duplicate auth impl | Migrate to central, deprecate/remove |
| GET | `/api/v1/website-audit/me` | MeController | Website Audit - Authentication (legacy) | authenticated | *(none)* | yes | Unique | Keep |
| GET | `/api/v1/website-audit/website-audits` | WebsiteAuditController | Website Audit - Website Audits | authenticated | website-audits | yes | Unique | Keep |
| POST | `/api/v1/website-audit/website-audits` | WebsiteAuditController | Website Audit - Website Audits | authenticated | website-audits | yes | Unique | Keep |
| GET | `/api/v1/website-audit/website-audits/jobs` | WebsiteAuditController | Website Audit - Website Audits | authenticated | website-audits | yes | Unique | Keep |
| POST | `/api/v1/website-audit/website-audits/jobs` | WebsiteAuditController | Website Audit - Website Audits | authenticated | website-audits | yes | Unique | Keep |
| GET | `/api/v1/website-audit/website-audits/jobs/{id}` | WebsiteAuditController | Website Audit - Website Audits | authenticated | website-audits | yes | Unique | Keep |
| POST | `/api/v1/website-audit/website-audits/jobs/{id}/cancel` | WebsiteAuditController | Website Audit - Website Audits | authenticated | website-audits | yes | Unique | Keep |
| GET | `/api/v1/website-audit/website-audits/{id}` | WebsiteAuditController | Website Audit - Website Audits | authenticated | website-audits | yes | Unique | Keep |
| POST | `/api/v1/website-audit/website-audits/{id}/fixes` | WebsiteAuditController | Website Audit - Website Audits | authenticated | website-audits | yes | Unique | Keep |
| GET | `/api/v1/website-audit/website-audits/{id}/report` | WebsiteAuditController | Website Audit - Website Audits | authenticated | website-audits | yes | Unique | Keep |
