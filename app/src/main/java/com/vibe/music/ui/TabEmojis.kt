package com.vibe.music.ui

import com.vibe.music.data.PlayerStyle

/** Emojis of the home tabs, in order: songs, favorites, playlists, albums, artists, folders. */
fun tabEmojis(style: PlayerStyle): List<String> = when (style) {
    PlayerStyle.GLASS -> "🎵 ❤️ 📜 💿 🎤 📁"
    PlayerStyle.VINYL -> "🎶 🌟 📚 💽 🎷 🗄️"
    PlayerStyle.CASSETTE -> "📼 👍 📋 📻 🎙️ 🗃️"
    PlayerStyle.IMMERSIVE -> "🎧 🤍 🗂️ 🖼️ 👤 📂"
    PlayerStyle.CIRCLE -> "⚡ 🔥 🎛️ 🔮 🕺 🧿"
    PlayerStyle.MINIMAL -> "♪ ♥ ≡ ◎ ☺ ▤"
    PlayerStyle.AURORA -> "✨ 💚 🌠 🌌 🧚 🏔️"
    PlayerStyle.SYNTHWAVE -> "🎹 💖 🕹️ 🌇 😎 🌴"
    PlayerStyle.OCEAN -> "🌊 🐚 🐠 🫧 🧜 ⚓"
    PlayerStyle.SAKURA -> "🌸 💮 🎐 🏵️ 👘 ⛩️"
    PlayerStyle.ROYAL -> "🎼 💎 📜 🏆 👑 🏰"
    PlayerStyle.MATRIX -> "💻 💚 🧬 💾 🤖 🗜️"
    PlayerStyle.SUNSET -> "🌅 🧡 🏜️ 🌞 🏄 ⛺"
    PlayerStyle.FOREST -> "🌿 💚 🍄 🌳 🦉 🏕️"
    PlayerStyle.ICE -> "❄️ 💙 🧊 ⛄ 🐧 🏔️"
    PlayerStyle.LAVA -> "🔥 ❤️‍🔥 🌋 ☄️ 🐉 🪨"
    PlayerStyle.GALAXY -> "🪐 ⭐ 🌌 🌕 👨‍🚀 🛰️"
    PlayerStyle.CANDY -> "🍭 💗 🍬 🍩 🧁 🎁"
    PlayerStyle.PERSIA -> "🪕 🌹 📜 🕌 🎤 🏺"
    PlayerStyle.CYBERPUNK -> "🤖 💛 🕶️ 🏙️ 🦾 💽"
    PlayerStyle.COFFEE -> "☕ 🤎 📖 🥐 🧑‍🍳 🫘"
    PlayerStyle.MOONLIGHT -> "🌙 🤍 🌠 🌕 🦉 🌃"
    PlayerStyle.RAINBOW -> "🌈 💜 🎨 🦄 🎉 🪁"
}.split(" ")
