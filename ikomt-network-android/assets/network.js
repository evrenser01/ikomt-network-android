(() => {
    if (document.documentElement.dataset.ikomtAndroid) return;
    document.documentElement.dataset.ikomtAndroid = 'true';

    if (/^\/(login-2|uye-girisi)\/?$/.test(location.pathname)
            && !document.body.classList.contains('logged-in')) {
        const form = document.querySelector('form input[type="password"]')?.form;
        const heading = [...document.querySelectorAll('h2')].find(
            node => node.textContent.includes('Tekrar hoş geldiniz'));
        if (form && heading) {
            let panel = form.parentElement;
            while (panel && !panel.contains(heading)) panel = panel.parentElement;
            if (panel && panel !== document.body) {
                document.body.classList.add('ikomt-app-login');
                panel.classList.add('ikomt-app-login-panel');
                heading.textContent = 'Üye girişi';
                const lead = heading.nextElementSibling;
                if (lead?.tagName === 'P') lead.hidden = true;
                const heroHeading = [...document.querySelectorAll('h1')].find(
                    node => node.textContent.includes('Klinik yolculuğunuza'));
                for (let parent = panel.parentElement; parent && parent !== document.body;
                        parent = parent.parentElement) {
                    parent.classList.add('ikomt-app-login-container');
                    for (const child of parent.children) {
                        if (heroHeading && child.contains(heroHeading) && !child.contains(panel)) {
                            child.classList.add('ikomt-app-login-hero');
                        }
                    }
                }
                const brand = document.createElement('div');
                brand.className = 'ikomt-app-login-brand';
                const logo = document.querySelector('#main-header .site-branding img, #mobile-header .site-branding img');
                if (logo && (logo.currentSrc || logo.src)) {
                    const image = document.createElement('img');
                    image.src = logo.currentSrc || logo.src;
                    image.alt = 'IKOMT Network';
                    brand.append(image);
                } else {
                    brand.textContent = 'IKOMT Network';
                }
                panel.before(brand);
                const loginStyle = document.createElement('style');
                loginStyle.textContent = `
                    body.ikomt-app-login {margin:0;background:#f1f5f2;color:#102e29}
                    .ikomt-app-login #main-header,.ikomt-app-login #mobile-header,
                    .ikomt-app-login #colophon,.ikomt-app-login .chaty-widget,
                    .ikomt-app-login .chaty-widget-container,
                    .ikomt-app-login .ikomt-app-login-hero {display:none!important}
                    .ikomt-app-login .ikomt-app-login-container {
                        display:block!important;min-height:0!important;height:auto!important;
                        width:auto!important;max-width:none!important;padding:0!important;
                        margin:0!important;background:transparent!important;overflow:visible!important;
                        border:0!important;box-shadow:none!important}
                    .ikomt-app-login .ikomt-app-login-brand {
                        display:grid;place-items:center;padding:22px 16px;background:#102e29;
                        color:#fff;font:700 22px/1.2 system-ui,sans-serif}
                    .ikomt-app-login-brand img {display:block;width:auto;height:46px;max-width:80%;object-fit:contain}
                    .ikomt-app-login .ikomt-app-login-panel {
                        box-sizing:border-box;width:calc(100% - 32px);max-width:440px;
                        min-width:0;min-height:0;margin:16px auto 24px!important;
                        padding:20px!important;background:white;border:1px solid #dce6df;
                        border-radius:20px;box-shadow:0 8px 26px #12302b12;color:#102e29}
                    .ikomt-app-login-panel h2 {font:700 26px/1.15 system-ui,sans-serif!important;
                        margin:0 0 16px!important;color:#102e29!important;letter-spacing:-.02em}
                    .ikomt-app-login-panel h2 ~ p[hidden] {display:none!important}
                    .ikomt-app-login-panel form {margin:0!important}
                    .ikomt-app-login-panel label {font-size:14px!important;line-height:1.35!important}
                    .ikomt-app-login-panel :is(input[type=text],input[type=email],input[type=password],input[autocomplete=current-password]) {
                        box-sizing:border-box;max-width:100%;min-height:46px;font-size:16px!important}
                    .ikomt-app-login-panel :is(input[type=submit],button[type=submit]) {
                        min-height:46px;width:100%;border-radius:12px!important}
                `;
                document.head.append(loginStyle);
            }
        }
        return;
    }

    document.addEventListener('click', event => {
        const preview = event.target.closest('[data-ikomt-preview][data-pdf-url]');
        if (!preview) return;
        const url = new URL(preview.dataset.pdfUrl, location.href);
        if (url.origin !== location.origin || url.pathname !== '/wp-admin/admin-post.php'
                || url.searchParams.get('action') !== 'ikomt_download_classroom_material') return;
        event.preventDefault();
        event.stopImmediatePropagation();
        location.assign(url.href);
    }, true);

    const profile = '/profilim/?ikomt_panel=ders';
    const lessonsShortcut = profile + '&ikomt_android_lessons=1';
    const directLessons = location.pathname === '/profilim/'
        && new URLSearchParams(location.search).has('ikomt_android_lessons')
        && !new URLSearchParams(location.search).has('ikomt_thread');
    if (directLessons) document.documentElement.dataset.ikomtAndroidLessons = 'true';

    const readKey = 'ikomt-android-read-attendance-v1';
    let readDays = new Set();
    try {
        const stored = JSON.parse(localStorage.getItem(readKey) || '[]');
        if (Array.isArray(stored)) readDays = new Set(stored);
    } catch {
        // Keep the current screen usable when WebView storage is unavailable.
    }
    const shortcuts = [
        ['Ana Sayfa', '/'],
        ['Derslerim', lessonsShortcut],
        ['Makaleler', '/makaleler/'],
        ['Takvim', profile + '&ikomt_android_calendar=1'],
        ['Bildirimler', profile + '&ikomt_android_inbox=1'],
    ];

    const style = document.createElement('style');
    style.textContent = `
        #mobile-header .site-main-header-inner-wrap {flex-direction:row-reverse;justify-content:flex-end;gap:8px}
        #mobile-header #mobile-toggle {position:relative;min-width:44px;min-height:44px}
        .ikomt-android-badge {display:inline-block;margin-left:8px;padding:1px 6px;
            background:#b53d26;color:#fff;border-radius:999px;font-size:.75rem;line-height:1.4}
        #mobile-toggle .ikomt-android-badge {position:absolute;top:1px;right:1px;margin:0}
        #ikomt-android-shortcuts {padding:0 20px 12px}
        #ikomt-android-shortcuts a {display:block;color:inherit;padding:11px 4px;
            font-size:1rem;font-weight:650;text-decoration:none;border-bottom:1px solid currentColor}
        .ikomt-android-agenda {width:calc(100% - 32px);max-width:1080px;margin:16px auto;
            padding:18px 20px;background:#edf5ee;color:#163a29;border:1px solid #cfdfd2;
            border-radius:16px;box-sizing:border-box;scroll-margin-top:85px}
        .ikomt-android-attendance {display:block;font-weight:700}
        #ikomt-android-mark-read {margin:0 0 12px;padding:8px 12px;border:1px solid #91ad98;
            border-radius:8px;background:#edf5ee;color:#163a29;font-size:.875rem}
        .ikomt-android-agenda h2 {color:inherit;font-size:1.15rem;margin:0 0 6px}
        .ikomt-android-agenda p {margin:4px 0}
        .ikomt-android-agenda ul {margin:12px 0 0;padding-left:22px}
        .ikomt-android-agenda a {display:inline-block;margin-top:8px;color:#184e36}
        [data-ikomt-android-lessons] .ikomt-profile-panel-tabs {display:none!important}
        [data-ikomt-android-lessons] #ikomt-ders-panel {scroll-margin-top:76px}
        .ikomt-member-page .ikomt-lesson-accordion {
            border:1px solid #d8e5dc!important;border-radius:19px!important;
            background:#fff;box-shadow:0 3px 18px #173b2610;overflow:hidden
        }
        .ikomt-member-page .ikomt-lesson-accordion[open] {border-color:#a7bdac!important}
        .ikomt-member-page .ikomt-lesson-accordion > summary {
            display:grid!important;grid-template-columns:minmax(0,1fr) auto;
            gap:10px 12px!important;padding:14px 16px!important;align-items:center
        }
        .ikomt-member-page .ikomt-lesson-accordion__title {grid-column:1;grid-row:1;gap:4px}
        .ikomt-member-page .ikomt-lesson-accordion__title strong {color:#153c2c;font-size:1.05rem}
        .ikomt-member-page .ikomt-lesson-accordion__title small {font-size:.8rem;color:#526b5f}
        .ikomt-member-page .ikomt-lesson-accordion__chevron {grid-column:2;grid-row:1}
        .ikomt-member-page .ikomt-lesson-accordion__attendance {
            grid-column:1/-1;display:flex!important;flex-wrap:wrap;justify-content:flex-start!important;
            gap:8px 14px!important;margin:0!important
        }
        .ikomt-member-page .ikomt-lesson-accordion__attendance > span {
            display:flex;flex-direction:row;align-items:center;gap:6px
        }
        .ikomt-member-page .ikomt-lesson-accordion__attendance small {font-size:.76rem}
        .ikomt-member-page .ikomt-lesson-accordion__access {
            grid-column:1/-1;justify-self:start;padding:4px 9px!important;min-height:0!important;
            font-size:.76rem!important;border-radius:8px!important
        }
        .ikomt-member-page .ikomt-lesson-accordion[open]:has([data-ikomt-preview][data-pdf-url])
            > summary .ikomt-lesson-accordion__access.is-open,
        .ikomt-member-page .ikomt-lesson-accordion:has([data-ikomt-preview][data-pdf-url])
            .ikomt-lesson-accordion__notice.is-open {display:none!important}
        .ikomt-member-page .ikomt-lesson-accordion__body {padding:12px!important;background:#f4f8f4}
        .ikomt-member-page .ikomt-material-card {
            border:1px solid #dce8de!important;padding:12px!important;border-radius:14px!important;
            background:#fff
        }
        .ikomt-member-page .ikomt-material-card__main {
            display:grid!important;grid-template-columns:36px minmax(0,1fr) auto!important;
            gap:9px!important;align-items:center
        }
        .ikomt-member-page .ikomt-material-card__symbol {width:36px!important;height:36px!important;
            border-radius:10px!important;font-size:1rem!important}
        .ikomt-member-page .ikomt-material-card__text {min-width:0}
        .ikomt-member-page .ikomt-material-card__text small {font-size:.68rem;letter-spacing:.055em}
        .ikomt-member-page .ikomt-material-card__text strong {font-size:1rem}
        .ikomt-member-page .ikomt-preview-toggle {
            grid-column:3!important;justify-self:end;padding:0 12px!important;min-height:44px!important;
            border-radius:10px!important;background:#154c37!important;color:#fff!important;
            font-size:.78rem!important;white-space:nowrap
        }
        @media (max-width:350px) {
            .ikomt-member-page .ikomt-preview-toggle {grid-column:2/-1!important;justify-self:stretch}
        }
    `;
    document.head.append(style);

    const drawer = document.querySelector('#mobile-drawer');
    const drawerContent = drawer && drawer.querySelector('.drawer-content');
    if (drawerContent) {
        drawer.classList.replace('popup-drawer-side-right', 'popup-drawer-side-left');
        const nav = document.createElement('nav');
        nav.id = 'ikomt-android-shortcuts';
        nav.setAttribute('aria-label', 'IKOMT Network kısayolları');
        for (const [label, href] of shortcuts) {
            const link = document.createElement('a');
            link.href = href;
            link.textContent = label;
            if (label === 'Bildirimler') link.id = 'ikomt-android-drawer-notifications';
            link.addEventListener('click', () => {
                if (link.pathname === location.pathname && link.search === location.search) {
                    const close = drawer.querySelector('.menu-toggle-close');
                    if (close) close.click();
                }
            });
            nav.append(link);
        }
        drawerContent.prepend(nav);
    }

    const onProfile = location.pathname === '/profilim/';
    function readStaffData(page) {
        const data = page.getElementById('ikomt-lesson-staff-data');
        if (!data) return null;
        try {
            const parsed = JSON.parse(data.textContent);
            return parsed && typeof parsed === 'object' ? parsed : null;
        } catch { return null; }
    }
    let staffData = readStaffData(document) || {};
    const staffPath = shortcuts[3][1] + '#ikomt-education-calendar';
    let assigned = Array.isArray(staffData.lessons) ? staffData.lessons : [];
    const staffClasses = onProfile && new URLSearchParams(location.search).has('ikomt_android_classes');
    const staffClassesPath = profile + '&ikomt_android_classes=1';
    const staffArea = document.querySelector('.ikomt-staff-classrooms');
    const staffSchedule = onProfile && new URLSearchParams(location.search).has('ikomt_android_staff');
    const inbox = onProfile && new URLSearchParams(location.search).has('ikomt_android_inbox');
    const lessonsPanel = document.getElementById('ikomt-ders-panel');
    const lessonsMain = lessonsPanel?.closest('main');

    if (onProfile) {
        const main = document.querySelector('main');
        const cardLabel = link => link.querySelector('strong, h2, h3')?.textContent.trim()
            || link.textContent.trim().replace(/\s+/g, ' ');
        const profileCards = [...((directLessons ? document : main)?.querySelectorAll('a') || [])].filter(link =>
            /^IKOMT\s*(Education|Profile|Clinic)\b/iu.test(cardLabel(link)));
        const hasEducation = Boolean(assigned.length || lessonsPanel?.querySelector(
            '.ikomt-lesson-accordion, .ikomt-staff-classrooms a[href*="ikomt_class_id"]'
        ));
        for (const card of profileCards) {
            const label = cardLabel(card);
            if (directLessons || /^IKOMT\s*Education\b/iu.test(label)) card.hidden = true;
        }
        for (const details of document.querySelectorAll('details')) {
            const label = details.querySelector(':scope > summary')?.textContent || '';
            if (/WhatsApp\s+soru.*bildirim/iu.test(label)) details.classList.add('ikomt-account-hidden');
        }
        let settings = document.getElementById('ikomt-hesap-ayarlari');
        const deletion = document.getElementById('ikomt-silme-denemesi');
        const codeRequest = deletion?.querySelector('form input[name="step"][value="send"]')?.form;
        if (codeRequest) {
            const browserLink = document.createElement('a');
            browserLink.className = 'button';
            browserLink.href = '/profilim/?ikomt_android_external_deletion=1';
            browserLink.textContent = 'Tarayıcıda kod iste';
            const instructions = document.createElement('p');
            instructions.textContent = 'Tarayıcıda aynı test hesabıyla giriş yapıp kod isteyin. Bildirime bu uygulamadan dokunun, ardından kodu tarayıcıya girin.';
            codeRequest.replaceWith(browserLink, instructions);
        }
        const accountParams = new URLSearchParams(location.search);
        const networkHub = accountParams.get('ikc_hub') === 'profile';
        const accountView = accountParams.has('ikomt_android_profile')
            || accountParams.get('ikomt_silme_kodu') === '1'
            || accountParams.has('ikomt_deletion_status');
        const clinicAccount = document.getElementById('ikomt-clinic-hesap');
        if (clinicAccount && networkHub) {
            clinicAccount.classList.add('ikomt-account-hidden');
        }
        if (accountView && settings) {
            settings.classList.add('ikomt-account-card');
            if (clinicAccount && !networkHub) {
                const clinicHeading = clinicAccount.querySelector('h2,h3,h4');
                if (clinicHeading) clinicHeading.hidden = true;
                const clinicTitle = clinicAccount.getAttribute('aria-labelledby');
                if (clinicTitle && document.getElementById(clinicTitle)?.hidden) {
                    clinicAccount.removeAttribute('aria-labelledby');
                    clinicAccount.setAttribute('aria-label', 'Clinic');
                }
                settings.append(clinicAccount);
            }
            // Move only existing account controls so verification and form submission are preserved.
            if (deletion && !deletion.contains(settings) && !settings.contains(deletion)) {
                settings.append(deletion);
            }
        }
        const footer = document.querySelector('footer, [role="contentinfo"]');
        if (!accountView && settings && footer && !footer.contains(settings)) {
            settings.classList.add('ikomt-footer-account');
            footer.append(settings);
            if (location.hash === '#ikomt-hesap-ayarlari') {
                requestAnimationFrame(() => settings.scrollIntoView({block: 'start'}));
            }
        }
    }

    if (directLessons && lessonsMain) {
        // Keep the server-rendered lesson controls and forms in their original containers.
        const lessonsTab = document.querySelector('[data-ikomt-panel-target="ders"]');
        if (lessonsTab && lessonsTab.getAttribute('aria-selected') !== 'true') lessonsTab.click();
        for (let node = lessonsPanel; node !== lessonsMain; node = node.parentElement) {
            node.hidden = false;
        }
        document.body.classList.add('ikomt-focus-lessons');
        if (!lessonsPanel.textContent.trim()) {
            const note = document.createElement('p');
            note.className = 'ikomt-android-agenda';
            note.textContent = 'Bu hesaba atanmış ders görünmüyor.';
            lessonsPanel.append(note);
        }
    }

    const calendar = onProfile
        && new URLSearchParams(location.search).has('ikomt_android_calendar');
    const home = location.pathname === '/';
    const signedIn = document.body.classList.contains('logged-in');

    const dashboard = signedIn && onProfile && !location.search && !location.hash;
    const therapistDirectory = '/fizyoterapist-bulmak-istiyorum/';
    const clinic = '/profilim/?ikc_hub=clinic';
    const networkProfile = '/profilim/?ikc_hub=profile';
    const notifications = shortcuts[4][1];
    let inboxEntries = Array.isArray(window.ikomtAndroidQuotes) ? window.ikomtAndroidQuotes : [];
    let attendanceUnread = 0;
    function storedIds(key) {
        try {
            const items = JSON.parse(localStorage.getItem(key) || '[]');
            return new Set(Array.isArray(items) ? items : []);
        } catch { return new Set(); }
    }
    function updateInboxBadge() {
        const read = storedIds('ikomt-read-quotes-v1');
        const removed = storedIds('ikomt-cleared-quotes-v1');
        const unread = attendanceUnread + inboxEntries.filter(item => !read.has(item.id) && !removed.has(item.id)).length;
        for (const id of ['mobile-toggle','ikomt-android-notifications','ikomt-android-drawer-notifications']) {
            const control = document.getElementById(id);
            if (!control) continue;
            const base = id === 'mobile-toggle' ? 'Menüyü aç' : 'Bildirimler';
            control.setAttribute('aria-label', unread ? base + ' · ' + unread + ' okunmamış bildirim' : base);
            let badge = control.querySelector('.ikomt-android-badge');
            if (!unread) { badge?.remove(); continue; }
            if (!badge) {
                badge = document.createElement('span');
                badge.className = 'ikomt-android-badge';
                badge.setAttribute('aria-hidden', 'true');
                control.append(badge);
            }
            badge.textContent = unread > 99 ? '99+' : String(unread);
        }
    }
    window.ikomtRefreshInboxBadge = entries => {
        inboxEntries = Array.isArray(entries) ? entries : [];
        updateInboxBadge();
    };
    let nextLessonCard;
    let pendingCard;
    let staffCard;

    const appPage = location.pathname.replace(/\/+$/, '');
    const podcastPage = appPage === '/podcast';
    const articlePage = appPage === '/makaleler' || document.body.classList.contains('single-post');
    if (signedIn || podcastPage || articlePage) {
        const panelStyle = document.createElement('style');
        panelStyle.textContent = `
            body.ikomt-panel-nav {background:#f8f6ef!important}
            .ikomt-account-hidden,#ikomt-clinic-hesap :is(h2,h3,h4)[hidden] {display:none!important}
            #ikomt-hesap-ayarlari.ikomt-account-card {
                box-sizing:border-box;width:calc(100% - 32px);max-width:640px;margin:20px auto;
                padding:20px;border:1px solid #d8e5db;border-radius:22px;background:#fffdf8;color:#16382c;
            }
            .ikomt-account-card > h2 {margin:0 0 12px}
            .ikomt-account-card #ikomt-clinic-hesap {margin:16px 0 0;padding:16px 0 0;border-top:1px solid #d8e5db}
            .ikomt-account-card :is(button,a.button) {white-space:normal;max-width:100%}
            #ikomt-sorular {scroll-margin-top:80px}
            .ikomt-app-editorial #masthead,
            .ikomt-app-chrome #main-header,.ikomt-app-chrome #mobile-header,
            .ikomt-panel-nav #colophon,.ikomt-panel-nav .chaty-widget,
            .ikomt-panel-nav .chaty-widget-container {display:none!important}
            .ikomt-panel-calendar main > :not(#ikomt-android-calendar),
            .ikomt-panel-inbox main > :not(#ikomt-inbox),
            .ikomt-classes-only main :is(.ikomt-classes-hidden) {display:none!important}
            #ikomt-education-calendar {scroll-margin-top:80px;margin-top:24px}
            #ikomt-education-calendar article {padding:14px;margin:8px 0;border:1px solid #d6e2d9;border-radius:14px;background:#fffdf7}
            #ikomt-education-calendar article p {margin:4px 0 0}
            .ikomt-staff-schedule main > :not(#ikomt-staff-schedule),
            .ikomt-focus-lessons .ikomt-member-hero,
            .ikomt-focus-lessons .ikomt-profile-panel-tabs,
            .ikomt-focus-lessons #ikomt-fizyoterapist-panel,
            .ikomt-focus-lessons #ikomt-clinic-hesap,
            .ikomt-focus-lessons main a[href*="ikomt_panel=fizyoterapist"],
            .ikomt-focus-lessons a[href*="ikc_hub=clinic"],
            .ikomt-focus-lessons [aria-label="Profil alanları"],
            .ikomt-focus-lessons main a[href*="ikc_hub=profile"],
            .ikomt-focus-lessons a[href*="/klinik-paneli/"],
            .ikomt-focus-lessons main .ikomt-member-empty {display:none!important}
            .ikomt-focus-lessons #ikomt-ders-panel {display:block!important}
            .ikomt-app-chrome main a[hidden], .ikomt-focus-lessons a[hidden], .ikomt-focus-lessons details[hidden] {display:none!important}
            .ikomt-footer-account {padding:18px 16px;color:inherit;scroll-margin-top:76px}
            .ikomt-footer-account :is(h2,a) {color:inherit}
            .ikomt-footer-account ul {list-style:none;margin:0;padding:0}
            .ikomt-footer-account li {margin:8px 0}
            #ikomt-inbox {max-width:640px;margin:0 auto;padding:20px 16px;color:#16382c}
            .ikomt-header-actions {display:flex;gap:6px;flex:none}
            .ikomt-header-exit {display:grid;place-items:center;width:44px;height:46px;border-radius:50%;background:#e3ece3;color:#16382c}
            .ikomt-header-exit svg,.ikomt-inbox-back svg {width:22px;height:22px}
            .ikomt-inbox-clean {display:block;margin:10px 0 12px auto;padding:6px 12px;
                border:1px solid #d6e2d9;border-radius:12px;color:#16382c;background:#fffdf7}
            .ikomt-inbox-heading {display:flex;align-items:center;gap:12px}
            .ikomt-inbox-back {display:grid;place-items:center;width:44px;height:44px;border-radius:50%;
                background:#e5eee7;color:#16382c;text-decoration:none;font-size:1.45rem}
            .ikomt-inbox-date {display:flex;align-items:center;gap:12px;margin:20px 0 8px;
                color:#526b60;font-size:.87rem;font-weight:700}
            .ikomt-inbox-date::before,.ikomt-inbox-date::after {content:"";flex:1;border-top:1px solid #d6e2d9}
            .ikomt-inbox-quote {background:#fffdf7;border:1px solid #dee8df;border-radius:14px;margin:8px 0}
            .ikomt-inbox-quote summary {display:grid;grid-template-columns:36px minmax(0,1fr) auto;
                gap:10px;align-items:start;padding:13px;list-style:none;cursor:pointer}
            .ikomt-inbox-quote summary::-webkit-details-marker {display:none}
            .ikomt-inbox-quote summary b,.ikomt-inbox-quote summary small {display:block;overflow-wrap:anywhere}
            .ikomt-inbox-quote summary small {color:#486353;margin-top:4px}
            .ikomt-inbox-quote[open] summary small {display:none}
            .ikomt-inbox-quote time {font-size:.78rem;color:#486353;font-variant-numeric:tabular-nums}
            .ikomt-inbox-quote p {margin:0;padding:0 16px 12px 59px;overflow-wrap:anywhere}
            .ikomt-inbox-symbol {display:grid;place-items:center;background:#e5eee7;border-radius:10px;
                min-height:36px;font-size:1.35rem}
            .ikomt-inbox-symbol-quote {font-size:1.65rem;line-height:1}
            .ikomt-inbox-quote summary b {font-weight:600}
            .ikomt-inbox-quote.is-unread {background:#edf6ee;border-color:#a7c9b0;
                box-shadow:inset 3px 0 #20794f}
            .ikomt-inbox-quote.is-unread summary b {font-weight:800}
            .ikomt-inbox-unread {display:inline-block;margin-inline-start:7px;padding:2px 7px;
                border-radius:999px;background:#d4ead9;color:#154b34;font-size:.67rem;
                font-weight:750;line-height:1.4;vertical-align:middle}
            .ikomt-inbox-unread[hidden] {display:none!important}
            .ikomt-inbox-source-title {margin:22px 0 8px;font-size:1rem;color:#16382c}
            #ikomt-inbox h1 {margin:8px 0 16px;font:750 1.8rem/1.2 system-ui;color:inherit}
            #ikomt-app-header {position:sticky;top:0;z-index:9999;box-sizing:border-box;display:flex;align-items:center;
                justify-content:space-between;gap:12px;padding:10px 16px;background:#f8f6ef;color:#16382c;
                border-bottom:1px solid #dce4dc;font:800 1.25rem/1.2 system-ui,sans-serif}
            #ikomt-app-header a {text-decoration:none}
            .ikomt-panel-calendar #ikomt-android-calendar {max-width:608px;margin:16px auto;padding:20px}
            #ikomt-ders-panel,#yoklamalarim,#ikomt-question-thread {scroll-margin-top:76px}
            .ikomt-panel-home main > :not(#ikomt-panel-home) {display:none!important}
            * {scrollbar-width:none}
            *::-webkit-scrollbar {display:none;width:0;height:0}
            body.ikomt-panel-nav {padding-bottom:98px}
            #ikomt-panel-home {max-width:640px;margin:auto;padding:20px 16px;color:#16382c;font-family:system-ui,sans-serif}
            #ikomt-panel-home h1 {font:750 clamp(1.38rem,5.5vw,1.85rem)/1.1 system-ui;margin:14px 0 18px;color:inherit;letter-spacing:-.035em}
            #ikomt-panel-home header {display:flex;align-items:center;justify-content:space-between;gap:12px}
            #ikomt-panel-home .ikomt-brand {font-size:1.25rem;font-weight:800;letter-spacing:-.03em;color:#16382c}
            #ikomt-panel-home a {text-decoration:none}
            #ikomt-android-notifications {position:relative;display:grid;place-items:center;min-width:46px;min-height:46px;border-radius:50%;background:#e3ece3;color:#16382c}
            #ikomt-android-notifications svg {width:23px;height:23px}
            #ikomt-android-notifications .ikomt-android-badge {position:absolute;right:-6px;top:-3px;margin:0}
            .ikomt-next-lesson,.ikomt-pending-card {display:grid;gap:7px;padding:20px;border-radius:20px;background:#15392e;color:#fff6e5;margin-bottom:12px}
            .ikomt-next-lesson:hover,.ikomt-next-lesson:focus,.ikomt-next-lesson strong {color:#fff6e5}
            #ikomt-panel-home .ikomt-next-lesson {
                position:relative;min-height:154px;padding:22px 66px 22px 22px;
                border:1px solid #325748;align-content:center;
                background:radial-gradient(ellipse at top right,#2b604c,transparent 72%),#15392e;
                box-shadow:0 10px 25px #15392e20}
            #ikomt-panel-home .ikomt-staff-action:not([hidden]) {min-height:64px;display:flex;align-items:center;
                background:#15392e;color:#fff6e5;padding:14px 18px;border-radius:17px;font-weight:700}
            #ikomt-panel-home .ikomt-staff-action[hidden] {display:none}
            .ikomt-next-lesson span {color:#d2e5d8;font-size:.9rem}
            .ikomt-next-lesson .ikomt-lesson-label {font-size:.75rem;font-weight:700;letter-spacing:.08em;text-transform:uppercase}
            .ikomt-next-lesson strong {font-size:clamp(1.5rem,6vw,2rem);line-height:1.15;overflow-wrap:anywhere}
            .ikomt-lesson-symbol {position:absolute;top:20px;right:18px;display:grid;place-items:center;
                width:38px;height:38px;border-radius:12px;background:#ffffff1c}
            .ikomt-lesson-symbol svg,.ikomt-shortcut-symbol svg {width:21px;height:21px}
            .ikomt-pending-card {background:#e4efe5;color:#15392e}
            .ikomt-pending-card[hidden] {display:none}
            .ikomt-panel-links {display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px;margin-top:18px}
            #ikomt-panel-home .ikomt-panel-links a {display:grid;grid-template-columns:minmax(0,1fr) auto;
                align-content:space-between;gap:10px;min-height:102px;padding:13px;border:1px solid #dce4dc;
                border-radius:17px;color:#15392e;background:#fffdf7;font-weight:680;box-shadow:0 3px 9px #15392e0a}
            .ikomt-shortcut-symbol {grid-column:1/-1;display:grid;place-items:center;
                width:35px;height:35px;border-radius:10px;background:#e2eee5}
            .ikomt-panel-links a:nth-child(2) .ikomt-shortcut-symbol {background:#f1ead9}
            .ikomt-panel-links a:nth-child(3) .ikomt-shortcut-symbol {background:#e4edea}
            .ikomt-panel-links a:nth-child(4) .ikomt-shortcut-symbol {background:#f1e8e0}
            .ikomt-panel-links .ikomt-tile-arrow {color:#547967}
            #ikomt-panel-nav {overflow:hidden;position:fixed;z-index:10000;bottom:14px;left:14px;right:14px;display:grid;grid-template-columns:repeat(4,minmax(0,1fr));background:#fffdf9;border:1px solid #e1e8e2;border-radius:32px;padding:6px;gap:4px;box-shadow:0 8px 24px rgba(21,57,46,0.12);text-align:center}
            #ikomt-panel-nav :is(a,button) {display:grid;align-content:center;justify-items:center;gap:3px;min-height:56px;padding:6px 4px;color:#15392e;font:650 clamp(.67rem,2.7vw,.82rem)/1.2 system-ui;text-decoration:none;border:0;border-radius:26px;background:transparent;cursor:pointer}
            #ikomt-panel-nav svg {width:21px;height:21px}
            #ikomt-panel-nav :is([aria-current=page],[aria-expanded=true]) {background:#e4ede6;color:#15392e}
            #ikomt-panel-home a:focus-visible,#ikomt-panel-nav :is(a,button):focus-visible {outline:2px solid #477a63;outline-offset:-2px}
            #ikomt-modules-menu {position:fixed;inset:auto 0 0;margin:0 auto;width:min(100%,480px);
                max-width:100%;box-sizing:border-box;padding:20px;border:1px solid #dce4dc;border-radius:22px 22px 0 0;
                background:#fffdf7;color:#15392e;font-family:system-ui,sans-serif}
            #ikomt-modules-menu::backdrop {background:#102e2977}
            #ikomt-modules-menu header {display:flex;align-items:center;justify-content:space-between;gap:12px;margin-bottom:10px}
            #ikomt-modules-menu h2 {margin:0;color:inherit;font:750 1.25rem/1.3 system-ui}
            #ikomt-modules-menu a {display:block;padding:13px 10px;margin:0;color:inherit;
                border-top:1px solid #dce4dc;text-decoration:none;font-weight:650}
            #ikomt-modules-menu button {min-width:44px;min-height:44px;border:0;border-radius:50%;
                background:#e3ece3;color:#15392e;font-size:1.25rem}
            #yoklamalarim,#ikomt-ders-panel {scroll-margin-bottom:76px}
        `;
        document.head.append(panelStyle);
        const paths = [
            'M3 10l9-7 9 7v10H3z M9 20v-6h6v6',
            'M3 5h6l3 2 3-2h6v14h-6l-3 2-3-2H3z M12 7v14',
            'M6 9a6 6 0 0112 0c0 6 3 7 3 7H3s3-1 3-7 M10 20h4',
            'M12 11a4 4 0 100-8 4 4 0 000 8z M4 21v-2a8 6 0 0116 0v2z',
            'M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z',
            'M4 5h16v15H4z M8 3v4 M16 3v4 M4 10h16 M8 14h2 M14 14h2',
            'M6 3h8l4 4v14H6z M14 3v5h4 M9 12h6 M9 16h6',
            'M9 5a3 3 0 016 0v6a3 3 0 01-6 0z M5 10v1a7 7 0 0014 0v-1 M12 18v3 M9 21h6'
        ];
        function icon(index) {
            const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
            svg.setAttribute('viewBox', '0 0 24 24');
            svg.setAttribute('aria-hidden', 'true');
            const path = document.createElementNS(svg.namespaceURI, 'path');
            path.setAttribute('d', paths[index]);
            path.setAttribute('fill', 'none');
            path.setAttribute('stroke', 'currentColor');
            path.setAttribute('stroke-width', '1.65');
            path.setAttribute('stroke-linejoin', 'round');
            svg.append(path);
            return svg;
        }
        const nav = document.createElement('nav');
        nav.id = 'ikomt-panel-nav';
        nav.setAttribute('aria-label', 'IKOMT Network');
        const profilePage = '/profilim/?ikomt_android_profile=1';
        const current = dashboard ? 0 : directLessons || calendar ? 1
            : onProfile && new URLSearchParams(location.search).has('ikomt_android_profile') ? 3 : -1;
        const menu = document.createElement('dialog');
        menu.id = 'ikomt-modules-menu';
        menu.setAttribute('aria-labelledby', 'ikomt-modules-title');
        menu.innerHTML = '<header><h2 id="ikomt-modules-title">Modüller</h2>'
            + '<button type="button" aria-label="Kapat">×</button></header>'
            + '<a>Terapist Bul</a><a>IKOMT Clinic</a><a>Network Ağı</a>';
        const [directoryLink, clinicLink, networkLink] = menu.querySelectorAll('a');
        directoryLink.href = therapistDirectory;
        clinicLink.href = clinic;
        networkLink.href = networkProfile;
        const closeMenu = menu.querySelector('button');
        closeMenu.onclick = () => menu.close();
        menu.addEventListener('click', event => {
            if (event.target !== menu) return;
            const rect = menu.getBoundingClientRect();
            if (event.clientY < rect.top || event.clientX < rect.left || event.clientX > rect.right) menu.close();
        });
        document.body.append(menu);

        [['Ana Panel', '/profilim/', 0], ['Derslerim', lessonsShortcut, 1],
            ['Modüller', '', 4], ['Profil', profilePage, 3]]
            .forEach(([label, href, glyph], index) => {
                const control = document.createElement(href ? 'a' : 'button');
                control.append(icon(glyph), label);
                if (href) {
                    control.href = href;
                    if (index === current) control.setAttribute('aria-current', 'page');
                } else {
                    control.type = 'button';
                    control.setAttribute('aria-haspopup', 'dialog');
                    control.setAttribute('aria-controls', menu.id);
                    control.setAttribute('aria-expanded', 'false');
                    control.addEventListener('click', () => {
                        if (menu.open) return;
                        control.setAttribute('aria-expanded', 'true');
                        menu.showModal();
                    });
                    menu.addEventListener('close', () => control.setAttribute('aria-expanded', 'false'));
                }
                nav.append(control);
            });
        document.body.classList.add('ikomt-panel-nav');
        document.body.append(nav);
        if (directLessons && lessonsPanel) {
            const firstLesson = lessonsPanel.querySelector('.ikomt-lesson-accordion');
            if (firstLesson) {
                const headings = [...lessonsPanel.querySelectorAll('h2, h3, h4')];
                const firstClassHeading = headings.filter(heading =>
                    heading.compareDocumentPosition(firstLesson) & Node.DOCUMENT_POSITION_FOLLOWING
                    && heading.getClientRects().length
                ).pop();
                const target = firstClassHeading || firstLesson;
                target.style.scrollMarginTop = '76px';
                target.scrollIntoView({block:'start', behavior:'instant'});
            }
        }
        if (calendar) document.body.classList.add('ikomt-panel-calendar');
        if (inbox) {
            const main = document.querySelector('main');
            if (main) {
                const section = document.createElement('section');
                section.id = 'ikomt-inbox';
                const title = document.createElement('h1');
                title.textContent = 'Bildirimler';
                const heading = document.createElement('div');
                heading.className = 'ikomt-inbox-heading';
                const back = document.createElement('a');
                back.className = 'ikomt-inbox-back';
                back.href = '/profilim/';
                back.setAttribute('aria-label', 'Ana Panele dön');
                back.append(icon(paths.push('M15 5l-7 7 7 7') - 1));
                heading.append(back, title);
                section.append(heading);
                const sources = [...main.querySelectorAll('#yoklamalarim')];
                const clearedKey = 'ikomt-cleared-quotes-v1';
                let cleared = [];
                try {
                    const saved = JSON.parse(localStorage.getItem(clearedKey) || '[]');
                    if (Array.isArray(saved)) cleared = saved;
                } catch {}
                const quoteRows = Array.isArray(window.ikomtAndroidQuotes)
                    ? window.ikomtAndroidQuotes.filter(quote => !cleared.includes(quote.id)) : [];
                function acknowledge(id) {
                    location.assign('/profilim/?ikomt_android_ack_quote=' + encodeURIComponent(id));
                }
                delete window.ikomtAndroidQuotes;
                const selectedQuote = new URLSearchParams(location.search).get('ikomt_quote');
                let selectedCard;
                if (quoteRows.length) {
                    const clear = document.createElement('button');
                    clear.type = 'button';
                    clear.className = 'ikomt-inbox-clean';
                    clear.textContent = 'Mesaj bildirimlerini temizle';
                    clear.onclick = () => {
                        try {
                            const ids = [...new Set([...cleared, ...quoteRows.map(quote => quote.id)])];
                            localStorage.setItem(clearedKey, JSON.stringify(ids.slice(-500)));
                        } catch { return; }
                        acknowledge('all');
                        updateInboxBadge();
                        group.remove();
                        clear.remove();
                        if (!sources.length) {
                            const empty = document.createElement('p');
                            empty.textContent = 'Şu anda görüntülenecek bildirim yok.';
                            section.append(empty);
                        }
                    };
                    section.append(clear);
                    const group = document.createElement('div');
                    const timezone = 'Europe/Istanbul';
                    const dayFormat = new Intl.DateTimeFormat('en-CA', {timeZone: timezone,
                        year:'numeric', month:'2-digit', day:'2-digit'});
                    const dateFormat = new Intl.DateTimeFormat('tr-TR', {timeZone:timezone, dateStyle:'long'});
                    const timeFormat = new Intl.DateTimeFormat('tr-TR', {timeZone:timezone, timeStyle:'short'});
                    const now = Date.now();
                    const today = dayFormat.format(now);
                    const yesterday = dayFormat.format(now - 86400000);
                    const readKey = 'ikomt-read-quotes-v1';
                    let read = new Set();
                    try {
                        const stored = JSON.parse(localStorage.getItem(readKey) || '[]');
                        if (Array.isArray(stored)) read = new Set(stored);
                    } catch {}
                    let lastDay;
                    for (const quote of [...quoteRows].sort((a,b) => (b.received || 0) - (a.received || 0))) {
                        const timestamp = Number(quote.received);
                        const dated = timestamp > 0 && Number.isFinite(new Date(timestamp).getTime());
                        const day = dated ? dayFormat.format(timestamp) : 'older';
                        if (day !== lastDay) {
                            const divider = document.createElement('h2');
                            divider.className = 'ikomt-inbox-date';
                            divider.textContent = day === today ? 'Bugün' : day === yesterday ? 'Dün'
                                : dated ? dateFormat.format(timestamp) : 'Önceki bildirimler';
                            group.append(divider);
                            lastDay = day;
                        }
                        const card = document.createElement('details');
                        card.className = 'ikomt-inbox-quote';
                        const label = document.createElement('summary');
                        const symbol = document.createElement('span');
                        symbol.className = 'ikomt-inbox-symbol';
                        symbol.setAttribute('aria-hidden', 'true');
                        const isQuote = quote.type === 'daily_quote' || !quote.type;
                        symbol.classList.toggle('ikomt-inbox-symbol-quote', isQuote);
                        symbol.textContent = isQuote ? '❝' : '✉';
                        const copy = document.createElement('span');
                        const name = document.createElement('b');
                        name.textContent = quote.title;
                        const unreadLabel = document.createElement('span');
                        unreadLabel.className = 'ikomt-inbox-unread';
                        unreadLabel.textContent = 'Yeni';
                        unreadLabel.hidden = read.has(quote.id);
                        card.classList.toggle('is-unread', !unreadLabel.hidden);
                        name.append(unreadLabel);
                        function markRead() {
                            if (read.has(quote.id)) return;
                            read.add(quote.id);
                            unreadLabel.hidden = true;
                            card.classList.remove('is-unread');
                            try { localStorage.setItem(readKey, JSON.stringify([...read].slice(-200))); } catch {}
                            updateInboxBadge();
                        }
                        const snippet = document.createElement('small');
                        snippet.textContent = quote.body.length > 135 ? quote.body.slice(0, 134) + '…' : quote.body;
                        copy.append(name, snippet);
                        const time = document.createElement('time');
                        if (dated) {
                            time.dateTime = new Date(timestamp).toISOString();
                            time.textContent = timeFormat.format(timestamp);
                        }
                        label.append(symbol, copy, time);
                        const body = document.createElement('p');
                        body.textContent = quote.body;
                        body.style.whiteSpace = 'pre-wrap';
                        const source = document.createElement('p');
                        source.textContent = 'Kaynak: ' + quote.source;
                        card.append(label, body);
                        if (quote.type === 'question' || quote.type === 'reply') {
                            const profileLink = document.createElement('a');
                            profileLink.href = '/profilim/?ikomt_android_profile=1#ikomt-sorular';
                            profileLink.textContent = 'Profil’de soruları aç';
                            card.append(profileLink);
                            label.addEventListener('click', event => {
                                event.preventDefault();
                                markRead();
                                location.assign(profileLink.href);
                            });
                        } else if (quote.type === 'network_message' && quote.source === 'account-deletion-verification') {
                            const verificationLink = document.createElement('a');
                            verificationLink.href = '/profilim/?ikomt_silme_kodu=1#ikomt-silme-denemesi';
                            verificationLink.textContent = 'Hesap silme doğrulamasını aç';
                            card.append(verificationLink);
                        } else if (quote.source) {
                            card.append(source);
                        }
                        card.addEventListener('toggle', () => {
                            if (!card.open) return;
                            markRead();
                            acknowledge(quote.id);
                        });
                        if (quote.id === selectedQuote) {
                            card.open = true;
                            selectedCard = card;
                        }
                        group.append(card);
                    }
                    section.append(group);
                }
                if (sources.length) {
                    for (const source of sources) {
                        const sourceTitle = document.createElement('h2');
                        sourceTitle.className = 'ikomt-inbox-source-title';
                        sourceTitle.textContent = 'Yoklama';
                        section.append(sourceTitle, source);
                    }
                } else if (!quoteRows.length) {
                    const empty = document.createElement('p');
                    empty.className = 'ikomt-android-agenda';
                    empty.textContent = 'Şu anda görüntülenecek bildirim yok.';
                    section.append(empty);
                }
                main.prepend(section);
                if (selectedCard) requestAnimationFrame(() => selectedCard.scrollIntoView({block:'start'}));
                document.body.classList.add('ikomt-panel-inbox');
            }
        }


        const shellHeader = document.createElement('header');
        shellHeader.id = 'ikomt-app-header';
        const brand = document.createElement('span');
        brand.style.cssText = 'display:inline-flex;align-items:center;gap:7px;font-size:clamp(.88rem,4vw,1.18rem)';
        const mark = document.createElement('img');
        mark.src = 'data:image/png;base64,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';
        mark.alt = '';
        mark.style.cssText = 'width:34px;height:34px;padding:5px;box-sizing:border-box;background:#15392e;object-fit:contain;border-radius:10px';
        brand.append(mark, 'IKOMT Network');
        shellHeader.append(brand);
        const bell = document.createElement('a');
        bell.id = 'ikomt-android-notifications';
        bell.href = notifications;
        bell.setAttribute('aria-label', 'Bildirimler');
        bell.append(icon(2));
        const actions = document.createElement('div');
        actions.className = 'ikomt-header-actions';
        const exit = document.createElement('a');
        exit.className = 'ikomt-header-exit';
        exit.setAttribute('aria-label', 'Çıkış yap');
        exit.title = 'Çıkış yap';
        exit.href = [...document.links].find(link => link.origin === location.origin
            && link.pathname === '/wp-login.php' && new URLSearchParams(link.search).get('action') === 'logout')?.href
            || '/wp-login.php?action=logout&redirect_to=%2Flogin-2%2F';
        exit.append(icon(paths.push('M13 4H5v16h8 M10 12h11 M17 8l4 4-4 4') - 1));
        actions.append(bell, exit);
        shellHeader.append(actions);
        if (onProfile || podcastPage || articlePage || appPage === '/klinik-paneli' || appPage === therapistDirectory.replace(/\/$/, '')) {
            if (podcastPage || articlePage) document.body.classList.add('ikomt-app-editorial');
            if (!signedIn) actions.remove();
            document.body.classList.add('ikomt-app-chrome');
            document.body.prepend(shellHeader);
        }

        const main = document.querySelector('main');
        if (staffClasses && staffArea && main?.contains(staffArea)) {
            document.body.classList.add('ikomt-classes-only');
            for (let node = staffArea; node !== main; node = node.parentElement) {
                node.hidden = false;
                for (const sibling of node.parentElement.children) {
                    if (sibling !== node) sibling.classList.add('ikomt-classes-hidden');
                }
            }
            requestAnimationFrame(() => staffArea.scrollIntoView({block:'start'}));
        }
        if (staffSchedule && main) {
            document.body.classList.add('ikomt-staff-schedule');
            const screen = document.createElement('section');
            screen.id = 'ikomt-staff-schedule';
            screen.className = 'ikomt-android-agenda';
            const heading = document.createElement('h1');
            heading.textContent = 'Vereceğim Dersler';
            screen.append(heading);
            if (!assigned.length) {
                const empty = document.createElement('p');
                empty.textContent = 'Yaklaşan ders göreviniz yok.';
                screen.append(empty);
            }
            for (const lesson of assigned) {
                const row = document.createElement('article');
                row.className = 'ikomt-android-agenda';
                const title = document.createElement('strong');
                title.textContent = lesson.title + ' · ' + lesson.group;
                const date = document.createElement('p');
                date.textContent = lesson.date + ' · ' + (lesson.ongoing ? 'Devam ediyor' : lesson.days === 0 ? 'Bugün' : lesson.days + ' gün kaldı');
                row.append(title, date);
                screen.append(row);
            }
            main.prepend(screen);
        }
        if (dashboard && main) {
            document.body.classList.add('ikomt-panel-home');
            const panel = document.createElement('section');
            panel.id = 'ikomt-panel-home';
            panel.innerHTML = '<h1>Merhaba</h1><a class="ikomt-pending-card" hidden></a>'
                + '<a class="ikomt-next-lesson"><span class="ikomt-lesson-label">Sıradaki ders</span><strong>Ders takvimi</strong><span class="ikomt-lesson-date">Ders tarihlerini görüntüle</span><span class="ikomt-lesson-symbol"></span></a>'
                + '<a class="ikomt-pending-card" hidden></a><div class="ikomt-panel-links"></div>';
            const firstName = typeof staffData.name === 'string' ? staffData.name.trim().split(/\s+/)[0] : '';
            if (firstName) panel.querySelector('h1').textContent = 'Merhaba, '
                + firstName.charAt(0).toLocaleUpperCase('tr-TR') + firstName.slice(1);
            nextLessonCard = panel.querySelector('.ikomt-next-lesson');
            updateNextLessonCard();
            nextLessonCard.querySelector('.ikomt-lesson-symbol').append(icon(5));
            pendingCard = panel.querySelector('.ikomt-pending-card');
            pendingCard.href = notifications;
            staffCard = panel.querySelectorAll('.ikomt-pending-card')[1];
            staffCard.href = staffClassesPath;
            staffCard.hidden = !(assigned.length || staffData.staff || staffArea);
            staffCard.textContent = 'Ders Görevlerim ve Yoklamalar';
            staffCard.classList.add('ikomt-next-lesson', 'ikomt-staff-action');
            const tiles = [[...shortcuts[1], 1], [...shortcuts[3], 5],
                [...shortcuts[2], 6], ['Podcast', '/podcast/', 7]];
            for (const [label, href, glyph] of tiles) {
                const link = document.createElement('a');
                link.href = href;
                const arrow = document.createElement('span');
                arrow.setAttribute('aria-hidden', 'true');
                arrow.textContent = '›';
                arrow.className = 'ikomt-tile-arrow';
                const symbol = document.createElement('span');
                symbol.className = 'ikomt-shortcut-symbol';
                symbol.append(icon(glyph));
                link.append(symbol, label, arrow);
                panel.querySelector('.ikomt-panel-links').append(link);
            }
            main.prepend(panel);
        }
    }

    function attendanceDays(page) {
        const days = new Set();
        for (const row of page.querySelectorAll('#yoklamalarim li')) {
            const link = row.querySelector('a[href]');
            if (!link) continue;
            const params = new URL(link.getAttribute('href'), location.origin).searchParams;
            const group = params.get('ikomt_roll_class');
            const lesson = params.get('ikomt_roll_lesson');
            if (!group || !lesson) continue;
            for (const match of row.textContent.matchAll(/(\d+)\. gün:\s*Beyan bekliyor/g)) {
                days.add(JSON.stringify([group, lesson, match[1]]));
            }
        }
        return [...days];
    }

    function updateReadButton(page, unreadDays) {
        const heading = document.getElementById('ikomt-yoklamalarim-title');
        if (!heading) return;
        let button = document.getElementById('ikomt-android-mark-read');
        if (!button) {
            button = document.createElement('button');
            button.type = 'button';
            button.id = 'ikomt-android-mark-read';
            button.textContent = 'Okundu olarak işaretle';
            heading.after(button);
        }
        button.hidden = unreadDays.length === 0;
        button.onclick = () => {
            for (const day of unreadDays) readDays.add(day);
            try {
                localStorage.setItem(readKey, JSON.stringify([...readDays].slice(-1000)));
            } catch {
                // The read state remains available until this page closes.
            }
            showAttendance(page, false);
        };
    }

    function showAttendance(page, fresh = true) {
        const label = page.querySelector('#ikomt-yoklamalarim-title span')?.textContent;
        const pending = Number(label?.match(/(\d+) gün beyan bekliyor/)?.[1] || 0);
        if (fresh) document.documentElement.dataset.ikomtPendingAttendance = String(pending);
        const unreadDays = attendanceDays(page).filter(day => !readDays.has(day));
        const unread = unreadDays.length;
        updateReadButton(page, unreadDays);
        attendanceUnread = unread;
        updateInboxBadge();

        if (pendingCard) {
            pendingCard.hidden = pending === 0;
            pendingCard.textContent = pending ? 'Katılım bildir · ' + pending + ' gün beyan bekliyor' : '';
        }
        if (!home) return;
        let notice = document.getElementById('ikomt-android-attendance');
        if (!unread) {
            notice?.remove();
            return;
        }
        if (!notice) {
            notice = document.createElement('a');
            notice.id = 'ikomt-android-attendance';
            notice.className = 'ikomt-android-agenda ikomt-android-attendance';
            notice.href = shortcuts[4][1];
            notice.setAttribute('aria-live', 'polite');
            document.querySelector('main, #primary')?.prepend(notice);
        }
        const message = 'Yoklama · ' + unread + ' yeni bildirim';
        if (notice.textContent !== message) notice.textContent = message;
    }

    const dayMs = 86400000;
    const turkeyDate = new Intl.DateTimeFormat('en-GB', {
        timeZone: 'Europe/Istanbul', day: '2-digit', month: '2-digit', year: 'numeric'
    });
    function asCalendarDay(label) {
        const parts = label.trim().match(/^(\d{2})[./](\d{2})[./](\d{4})$/);
        if (!parts) return NaN;
        const [, day, month, year] = parts.map(Number);
        const value = new Date(Date.UTC(year, month - 1, day));
        return value.getUTCMonth() === month - 1 && value.getUTCDate() === day
            ? value.getTime() : NaN;
    }
    function updateNextLessonCard(participating) {
        if (!nextLessonCard) return;
        const teaching = assigned[0];
        const teachingDay = teaching ? asCalendarDay((teaching.date || '').split(/\s+[–—-]\s+/)[0]) : NaN;
        const showTeaching = teaching && (!participating || teaching.ongoing || teachingDay <= participating.day);
        const lesson = showTeaching ? teaching : participating;
        nextLessonCard.href = showTeaching ? staffPath : shortcuts[3][1];
        nextLessonCard.querySelector('.ikomt-lesson-label').textContent = showTeaching
            ? 'Sıradaki ders görevim' : 'Sıradaki ders';
        nextLessonCard.querySelector('strong').textContent = showTeaching
            ? teaching.title + (teaching.duration ? ' (' + teaching.duration + ' gün)' : '')
            : participating?.name || 'Ders takvimi';
        const remaining = showTeaching ? teaching.days : participating?.remaining;
        const when = showTeaching && teaching.ongoing ? 'Devam ediyor'
            : remaining === 0 ? 'Bugün' : remaining + ' gün kaldı';
        nextLessonCard.querySelector('.ikomt-lesson-date').textContent = lesson
            ? (showTeaching ? teaching.group + ' · ' : '') + lesson.date + ' · ' + when
            : 'Yaklaşan ders tarihi görünmüyor';
    }

    function readUpcoming(page) {
        const today = asCalendarDay(turkeyDate.format(new Date()));
        const upcoming = new Map();
        for (const node of page.querySelectorAll('.ikomt-lesson-accordion__title')) {
            const date = node.querySelector('small')?.textContent.trim();
            const name = node.querySelector('strong')?.textContent.trim();
            const day = date && asCalendarDay(date);
            if (name && day >= today) upcoming.set(name + '|' + date, {date, name, day});
        }
        return [...upcoming.values()].sort((a, b) => a.day - b.day)
            .map(lesson => ({...lesson, remaining: (lesson.day - today) / dayMs}));
    }
    function render(upcoming) {
        const main = document.querySelector('main, #primary');
        if (!main) return;
        const card = document.createElement('section');
        card.className = 'ikomt-android-agenda';
        card.id = 'ikomt-android-calendar';
        const heading = document.createElement('h2');
        heading.textContent = calendar ? 'Ders Takvimi' : 'Sıradaki ders';
        const status = document.createElement('p');
        const first = upcoming[0];
        if (first) {
            const when = first.remaining === 0 ? 'Bugün' : first.remaining + ' gün kaldı';
            status.textContent = first.name + ' · ' + when + ' · ' + first.date;
        } else {
            status.textContent = 'Derslerim ekranında yaklaşan bir tarih görünmüyor.';
        }
        card.append(heading, status);
        if (calendar && upcoming.length > 1) {
            const list = document.createElement('ul');
            for (const lesson of upcoming.slice(1)) {
                const item = document.createElement('li');
                item.textContent = lesson.date + ' · ' + lesson.name;
                list.append(item);
            }
            card.append(list);
        }
        if (!calendar) {
            const link = document.createElement('a');
            link.href = shortcuts[3][1];
            link.textContent = 'Ders takvimini aç';
            card.append(link);
        }
        if (calendar && (staffData.staff || assigned.length)) {
            const block = document.createElement('section');
            block.id = 'ikomt-education-calendar';
            const title = document.createElement('h2');
            title.textContent = 'Eğitim Takvimi';
            block.append(title);
            if (!assigned.length) {
                const empty = document.createElement('p');
                empty.textContent = 'Yaklaşan ders göreviniz yok.';
                block.append(empty);
            }
            for (const lesson of assigned) {
                const row = document.createElement('article');
                const name = document.createElement('strong');
                name.textContent = lesson.title + ' · ' + lesson.group;
                const date = document.createElement('p');
                date.textContent = lesson.date + ' · ' + (lesson.ongoing ? 'Devam ediyor' : lesson.days === 0 ? 'Bugün' : lesson.days + ' gün kaldı');
                row.append(name, date);
                block.append(row);
            }
            card.append(block);
            if (location.hash === '#ikomt-education-calendar') {
                requestAnimationFrame(() => block.scrollIntoView({block:'start'}));
            }
        }
        main.prepend(card);

    }

    if (calendar) render(readUpcoming(document));
    if (!signedIn) return;
    if (onProfile && location.hash === '#ikomt-sorular') {
        requestAnimationFrame(() => document.getElementById('ikomt-sorular')?.scrollIntoView());
    }
    updateInboxBadge();

    let checking = false;
    async function refreshAttendance() {
        if (checking || document.hidden) return;
        checking = true;
        const controller = new AbortController();
        const timeout = setTimeout(() => controller.abort(), 20000);
        try {
            const response = await fetch(profile, {
                credentials: 'same-origin', cache: 'no-store', signal: controller.signal
            });
            if (!response.ok) return;
            if (new URL(response.url).pathname !== '/profilim/') {
                showAttendance(document.createDocumentFragment());
                return;
            }
            const page = new DOMParser().parseFromString(await response.text(), 'text/html');
            const refreshedStaff = readStaffData(page);
            if (refreshedStaff) {
                staffData = refreshedStaff;
                assigned = Array.isArray(staffData.lessons) ? staffData.lessons : [];
            }
            if (staffCard) {
                const hasClasses = [...page.querySelectorAll('h2,h3,h4')].some(
                    heading => /yetkili olduğum sınıflar/iu.test(heading.textContent));
                staffCard.hidden = !(assigned.length || staffData.staff || hasClasses);
            }
            updateNextLessonCard(readUpcoming(page)[0]);
            if (home && !document.getElementById('ikomt-android-calendar')) {
                render(readUpcoming(page));
            }
            showAttendance(page);
        } catch {
            // Keep the last known count when a check fails.
        } finally {
            clearTimeout(timeout);
            checking = false;
        }
    }

    if (onProfile) showAttendance(document, false);
    refreshAttendance();
    setInterval(refreshAttendance, 5 * 60 * 1000);
    document.addEventListener('visibilitychange', () => {
        delete document.documentElement.dataset.ikomtPendingAttendance;
        if (!document.hidden) refreshAttendance();
    });
    window.addEventListener('pageshow', event => {
        if (event.persisted) {
            delete document.documentElement.dataset.ikomtPendingAttendance;
            refreshAttendance();
        }
    });
})();


    // Ensure Gizlilik ve Mevzuat section always displays the 4 iOS legal rows
    (function populateLegalSection() {
        const LEGAL_ITEMS = [
            { title: 'KVKK Üyelik Aydınlatma Metni', href: 'https://www.ikomt.net/gizlilik-politikasi/', icon: 'doc' },
            { title: 'Üyelik ve Kullanım Koşulları', href: 'https://www.ikomt.net/kullanim-kosullari/', icon: 'doc' },
            { title: 'Danışan Hesabı Aydınlatma Metni', href: 'https://www.ikomt.net/gizlilik-politikasi/', icon: 'user' },
            { title: 'Bildirim ve İletişim Tercihleri', href: 'https://www.ikomt.net/bildirim-tercihleri/', icon: 'bell' }
        ];
        function iconSvg(kind) {
            if (kind === 'user') return '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="#15392e" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="8" r="4"/><path d="M4 20c0-4 3.6-6 8-6s8 2 8 6"/></svg>';
            if (kind === 'bell') return '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="#15392e" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.73 21a2 2 0 0 1-3.46 0"/></svg>';
            return '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="#15392e" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><line x1="8" y1="13" x2="16" y2="13"/><line x1="8" y1="17" x2="13" y2="17"/></svg>';
        }
        function apply() {
            if (document.getElementById('ikomt-legal-ios-card')) return;
            const headings = [...document.querySelectorAll('h1,h2,h3,h4,div,p,span')];
            const target = headings.find(el => el.children.length === 0 && (el.textContent || '').trim() === 'Gizlilik ve Mevzuat');
            if (!target) return;
            const card = document.createElement('div');
            card.id = 'ikomt-legal-ios-card';
            card.style.cssText = 'margin:12px 0 20px;background:#ffffff;border:1px solid #e1e8e2;border-radius:20px;overflow:hidden;box-shadow:0 2px 10px rgba(21,57,46,0.04)';
            LEGAL_ITEMS.forEach((item, idx) => {
                const a = document.createElement('a');
                a.href = item.href;
                a.style.cssText = 'display:flex;align-items:center;gap:14px;padding:16px 18px;color:#15392e;text-decoration:none;font:600 15px/1.3 system-ui,sans-serif;' + (idx > 0 ? 'border-top:1px solid #edf1ed;' : '');
                a.innerHTML = iconSvg(item.icon) + '<span style="flex:1">' + item.title + '</span><span style="color:#8fa399;font-size:18px;line-height:1">›</span>';
                card.appendChild(a);
            });
            target.parentNode.insertBefore(card, target.nextSibling);
        }
        apply();
        new MutationObserver(apply).observe(document.documentElement, { childList: true, subtree: true });
    })();
