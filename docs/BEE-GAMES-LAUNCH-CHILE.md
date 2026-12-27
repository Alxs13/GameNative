# Bee Games — pre-commercial launch checklist (Chile)
Status: draft for technical, accounting and legal review. No live payments or commercial distribution authorized.

## Rights and distribution
1. Obtain written clarification from GameNative maintainers for proprietary shims/helpers listed in THIRD_PARTY_NOTICES; GPL-3.0 code may be sold with corresponding source and recipient freedoms. Do not assume rights over proprietary components.
2. Request written guidance from Valve and Epic for commercial local Android compatibility software, authentication, use of APIs, launchers and trademarks, whether client redistribution is permitted and any required agreement or fee. Do not offer a percentage as though an agreement exists. Do not distribute games or bypass DRM. Individual publishers may impose additional conditions.
3. Preserve original credits, license notices, exact corresponding source, and rights of recipients. A paywall for an official service does not make GPL modifications impossible. Remove or replace unauthorized components only after compatibility tests.
4. Search Bee Games and NEXUS trademarks before registration; consider software and service classes with an IP professional.

Official starting points:
- Steam Subscriber Agreement: https://store.steampowered.com/agreement/
- Steamworks: https://partner.steamgames.com/
- Epic Store EULA: https://legal.epicgames.com/store/eula
- Epic developer portal: https://dev.epicgames.com/
- INAPI: https://buscadormarcas.inapi.cl/

## Draft permission request (send only after review)
Subject: Commercial Android compatibility application — licensing and integration inquiry
Hello,
I am developing NEXUS Gaming by Bee Games, an Android local PC-game compatibility application. Users would acquire games through their own legitimate store accounts. We plan to charge USD 10 monthly for our application/service, not for access to games we do not own. We do not intend to redistribute games or bypass DRM.
Could you clarify whether commercial third-party launcher integration, authentication, relevant APIs, any redistribution of client components, and use of store branding are permitted, and what written agreements, technical requirements, or fees would apply? We are open to an appropriate commercial agreement. We will not distribute restricted components before receiving the necessary permissions.
Regards,
Alexis Olivares Olivares — Bee Games

## Chilean business and payments
- Decide with an accountant whether to operate as an individual or form a company (e.g. SpA). Register activity with SII, confirm classification and VAT treatment (generally 19% for taxable services), electronic tax documents, monthly declarations and treatment of foreign sales.
- https://www.registrodeempresasysociedades.cl/
- https://www.sii.cl/portales/emprendedor/
- Mercado Pago Chile supports recurring subscriptions and requires seller verification. Use hosted checkout and provider webhooks, never collect card data in NEXUS. Verify payout account and currency. USD 10 may require CLP pricing or a separate international provider. No processor configured.
- https://www.mercadopago.cl/developers/es/docs/subscriptions/overview
- Google Play digital subscriptions generally require Play Billing; automatic renewal fee listed as 15% subject to applicable program terms. Direct distribution has separate rules.
- https://support.google.com/googleplay/android-developer/answer/9858738
- https://support.google.com/googleplay/android-developer/answer/112622
- Before selling publish real seller/contact details, full price including applicable taxes, renewal, cancellation, refund and support rules. Review consumer protection obligations (SERNAC) and Ley 21.719 effective December 1, 2026. Minimize personal information, explain purposes, retention and rights, secure account identifiers. Do not collect RUT from players without a justified purpose.
- https://www.bcn.cl/leychile/Navegar?idNorma=1209272

## Owner access
The owner is Alexis Olivares Olivares. Use a separately verified account with a server-configured immutable ID; private identity proof if necessary is never stored in source, app or logs. No RUT login bypass. Free owner authorization renews without payments; administration requires recent MFA. The reference module is not an active login system.
## Release gate
No paid production release until rights clearance, real payment sandbox and webhook validation, authentication/owner provisioning, Android entitlement verification on all launch paths, secure permanent signing, privacy/consumer terms and device regression testing are complete. Current branch is intentionally not auto-built by nexus-test.yml.
