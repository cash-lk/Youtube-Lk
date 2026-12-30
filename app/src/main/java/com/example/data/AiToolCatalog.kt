package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Title
import androidx.compose.ui.graphics.vector.ImageVector

data class AiToolDefinition(
    val id: String,
    val titleEn: String,
    val titleSi: String,
    val subtitleEn: String,
    val subtitleSi: String,
    val placeholderEn: String,
    val placeholderSi: String,
    val icon: ImageVector,
    val isPremiumOnly: Boolean,
    val isImageTool: Boolean = false,
    val systemPrompt: String,
) {
    fun title(isSinhala: Boolean): String = if (isSinhala) titleSi else titleEn
    fun subtitle(isSinhala: Boolean): String = if (isSinhala) subtitleSi else subtitleEn
    fun placeholder(isSinhala: Boolean): String = if (isSinhala) placeholderSi else placeholderEn
}

object AiToolCatalog {
    val allTools: List<AiToolDefinition> = listOf(
        AiToolDefinition(
            id = "title_generator",
            titleEn = "Title Generator",
            titleSi = "මාතෘකා ජනකය",
            subtitleEn = "High-CTR, curiosity-driven video titles",
            subtitleSi = "වැඩි නැරඹුම් ගෙනෙන ආකර්ෂණීය මාතෘකා",
            placeholderEn = "e.g., How to start a tech YouTube channel in Sri Lanka with a smartphone",
            placeholderSi = "උදා: ස්මාර්ට්ෆෝන් එකකින් YouTube නාලිකාවක් ආරම්භ කරන්නේ කෙසේද?",
            icon = Icons.Rounded.Title,
            isPremiumOnly = false,
            systemPrompt = "You are a YouTube growth strategist specializing in Sri Lankan and global audiences. Generate 8 high-CTR, honest, click-worthy YouTube video titles numbered 1-8. Include estimated hook angle in parentheses.",
        ),
        AiToolDefinition(
            id = "description_generator",
            titleEn = "Description Writer",
            titleSi = "විස්තර ලේඛකයා",
            subtitleEn = "SEO descriptions with chapters & CTAs",
            subtitleSi = "SEO විස්තර, පරිච්ඡේද සහ ක්‍රියාමාර්ග",
            placeholderEn = "e.g., Colombo street food tour covering Pettah & Galle Face night eats",
            placeholderSi = "උදා: කොළඹ පිටකොටුවේ සහ ගාලු මුවදොර වීදි ආහාර සංචාරය",
            icon = Icons.Rounded.Description,
            isPremiumOnly = false,
            systemPrompt = "You are a YouTube SEO expert. Write a complete, well-structured YouTube description with a compelling 2-line hook, bulleted key takeaways, suggested timestamp chapters, subscribe CTA, and 5 relevant hashtags.",
        ),
        AiToolDefinition(
            id = "seo_tags",
            titleEn = "SEO Tags Generator",
            titleSi = "SEO ටැග් ජනකය",
            subtitleEn = "Comma-separated search ranking tags",
            subtitleSi = "සෙවුම් ප්‍රශස්තකරණ ටැග් ලැයිස්තුව",
            placeholderEn = "e.g., Sinhala React Native tutorial for beginners 2026",
            placeholderSi = "උදා: සිංහල Android app සාදන පාඩම",
            icon = Icons.Rounded.AutoAwesome,
            isPremiumOnly = false,
            systemPrompt = "You are a YouTube SEO specialist. Return 25 high-intent YouTube video tags mixing short-tail, long-tail, and discovery phrases. First give a comma-separated block ready to paste into YouTube Studio (under 500 characters total), then briefly group top keyword themes.",
        ),
        AiToolDefinition(
            id = "viral_ideas",
            titleEn = "Viral Video Ideas",
            titleSi = "වයිරල් වීඩියෝ අදහස්",
            subtitleEn = "Fresh concepts built for retention & shares",
            subtitleSi = "වැඩි බෙදාගැනීම් ලබාගත හැකි නව අදහස්",
            placeholderEn = "e.g., Personal finance & investing niche for young Sri Lankans",
            placeholderSi = "උදා: තරුණ පරපුරට මුදල් ඉතිරි කිරීම සහ ආයෝජනය",
            icon = Icons.Rounded.Lightbulb,
            isPremiumOnly = false,
            systemPrompt = "You are a YouTube creative director. Generate 7 viral-potential video concepts with: Title, Hook (first 5 seconds), Target Emotion, and Why It Performs.",
        ),
        AiToolDefinition(
            id = "hashtag_generator",
            titleEn = "Hashtag Generator",
            titleSi = "හෑෂ්ටැග් ජනකය",
            subtitleEn = "Targeted Shorts & long-form hashtags",
            subtitleSi = "Shorts සහ දිගු වීඩියෝ සඳහා හෑෂ්ටැග්",
            placeholderEn = "e.g., Ella Nine Arch Bridge sunrise drone vlog",
            placeholderSi = "උදා: ඇල්ල නව ආරුක්කු පාලම සංචාරක වීඩියෝව",
            icon = Icons.Rounded.Tag,
            isPremiumOnly = false,
            systemPrompt = "Generate 18 effective YouTube hashtags grouped into: Broad (6), Niche (6), and Sri Lanka/Regional Discovery (6). Include a ready-to-paste top-3 line for above the video title.",
        ),
        AiToolDefinition(
            id = "content_planner",
            titleEn = "AI Content Planner",
            titleSi = "AI අන්තර්ගත සැලසුම්කරු",
            subtitleEn = "30-day upload calendar & format mix",
            subtitleSi = "දින 30ක උඩුගත කිරීමේ සැලසුම",
            placeholderEn = "e.g., 4-week plan for a Sinhala cooking channel, 2 long videos + 3 Shorts/week",
            placeholderSi = "උදා: සිංහල ඉවුම් පිහුම් නාලිකාවක් සඳහා සති 4ක සැලසුම",
            icon = Icons.Rounded.CalendarMonth,
            isPremiumOnly = false,
            systemPrompt = "Create a practical 4-week YouTube upload calendar mixing Long-form videos and Shorts. For each entry include Week/Day, Format, Working Title, Goal, and Hook tip.",
        ),
        AiToolDefinition(
            id = "script_writer",
            titleEn = "AI Script Writer",
            titleSi = "AI තිර රචකයා",
            subtitleEn = "Retention-engineered intros, body & outros",
            subtitleSi = "සම්පූර්ණ වීඩියෝ පිටපත් සහ ආරම්භක කොටස්",
            placeholderEn = "e.g., 8-minute breakdown on editing YouTube videos faster on mobile",
            placeholderSi = "උදා: ජංගම දුරකථනයෙන් වේගයෙන් වීඩියෝ සංස්කරණය කරන ආකාරය",
            icon = Icons.Rounded.EditNote,
            isPremiumOnly = true,
            systemPrompt = "Write an engaging, camera-ready YouTube video script with: [0:00 HOOK], [PATTERN INTERRUPT], [MAIN POINTS with B-roll cues], [ENGAGEMENT PROMPT], and [OUTRO CTA]. Write naturally for speaking aloud.",
        ),
        AiToolDefinition(
            id = "thumbnail_generator",
            titleEn = "Thumbnail Generator",
            titleSi = "සිඟිති රූප ජනකය",
            subtitleEn = "Real 16:9 AI thumbnails saved to device",
            subtitleSi = "සැබෑ 16:9 AI සිඟිති රූප ජනනය",
            placeholderEn = "e.g., Excited creator holding a smartphone with glowing red analytics chart behind",
            placeholderSi = "උදා: රතු පැහැති වර්ධන ප්‍රස්තාරයක් සමඟ ස්මාර්ට්ෆෝන් එකක් අතින් ගත් නිර්මාණකරුවෙක්",
            icon = Icons.Rounded.Image,
            isPremiumOnly = true,
            isImageTool = true,
            systemPrompt = "Generate a high-CTR 16:9 YouTube thumbnail image.",
        ),
    )

    fun byId(id: String): AiToolDefinition = allTools.firstOrNull { it.id == id } ?: allTools.first()
}
