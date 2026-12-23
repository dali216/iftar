# إفطار صائم - جمعية رواد الخير

- `/` تطبيق توزيع الإفطار بالـ QR (`index.html`, `schema.sql`)
- `/members` تطبيق المتطوعين: الحضور، المهام، النقاط، مشاركة GPS أثناء المهمة، وخريطة مباشرة للإدارة.
- Dashboard الإدارة يعرض منحنيات الحضور والوجبات لآخر 7 أيام.

## Installation
1. Supabase > SQL Editor:
   - Iftar: `schema.sql`
   - Members: `members/schema.sql`, `members/upgrade.sql`, `members/upgrade2.sql`, `members/upgrade3.sql` (b el tartib)
2. Fi kol `index.html` 7ot `URL_` w `KEY` (anon / publishable key).
3. GitHub: Settings > Pages > Deploy from a branch > `main` / `(root)`.
4. Sajjel compte, mba3d khadem el requête elli fi ekher `schema.sql` bech twalli admin.

## Sécurité
- Ma t7otch `service_role` / secret key fi ay fichier.
- Ma t7otch liste el codes, el cartes, wala ma3loumet el 3ayelet fil repo.
