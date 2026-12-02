Aira AI v3 (Android)

NAYA: design jaisa interface (orb, voice screen, image sheet), tasveer banana, zyada options, background mein chalna.

BUILD: Android Studio > File > Open > is folder ko kholen > Gradle sync > phone par Run.

SETUP (app ke andar, upar-left menu ☰):
1. Anthropic API key. 2. Optional: ElevenLabs key + Voice ID (realistic awaaz).
3. Accessibility on (Android 13+: pehle App info > teen dots > "Allow restricted settings").
4. Notification access, Overlay, aur Battery = Unrestricted.
5. Contacts, Call, SMS, Mic ki ijazat.
6. Neeche gradient mic dabayein: Aira background service mein sunna shuru kar degi. App band karke bhi bolein: "Aira, ...".

COMMANDS: WhatsApp/SMS/call, app kholna, scroll, notifications, alarm, battery, torch, volume, screenshot, lock, tasveer banana ("Aira, ek billi ki cartoon tasveer banao"), aur kisi bhi app mein screen dekh kar kaam.

NOTES:
- Tasveer: Pollinations (muft, key nahi). Gallery mein Pictures/Aira. Video generation abhi nahi.
- "⚡ Fast" chip tez/sasta model (Haiku) on karta hai.
- Background: foreground service + notification "Aira sun rahi hai" (Band karein button). Phone restart ke baad mic service khud shuru nahi hoti (Android ki pabandi); app kholein aur mic dabayein.

v4: GOOGLE AI STUDIO (GEMINI) SUPPORT
- Menu ☰ mein "Brain: anthropic" button dabakar "gemini" karein, phir Google AI Studio key (aistudio.google.com/apikey) paste karein.
- Model khali chhorein to gemini-2.5-flash chalega. 404/model error aaye to AI Studio par jo naya model naam ho wo likh dein.
- "⚡ Fast" chip sirf Claude brain par asar karta hai.
