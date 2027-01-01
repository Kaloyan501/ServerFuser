import { defineConfig } from 'vitepress'
import { srcLinks } from './srcLinks'

export default defineConfig({
    title: 'ServerFuser',
    markdown: { config: md => { md.use(srcLinks) } },
    description: 'Fuse several Minecraft servers into one network',
    base: '/ServerFuser/',
    themeConfig: {
        search: { provider: 'local' },
        outline: [2, 3],
        nav: [
            { text: 'Docs', link: '/overview/' },
            { text: 'GitHub', link: 'https://github.com/Kaloyan501/ServerFuser' },
        ],
        sidebar: [
            { text: 'Overview', items: [
                { text: 'What is ServerFuser', link: '/overview/' },
                { text: 'Project Structure', link: '/overview/project_structure.md' },
            ]},
            { text: 'Subprojects', collapsed: true,items: [
                { text: 'Proxy', link: '/subprojects/proxy.md' },
                { text: 'Protocol', link: '/subprojects/protocol.md'},
                { text: 'NeoForge', link: '/subprojects/neoforge.md'},
                { text: 'Fabric', link: '/subprojects/fabric.md'},
                { text: 'Common', link: '/subprojects/common.md'}
            ]},
            { text: 'Subsystems', collapsed: true, items: [
                { text: 'Handshake', link: '/subsystems/handshake.md' },
                { text: 'Player and Entity Transfer', link: '/subsystems/player_and_entity_transfer.md' },
                { text: 'Time and Weather Sync', link: '/subsystems/time_weather_sync.md'}
            ]},
            { text: 'Misc', collapsed: true, items: [
                { text: 'Interconnect Config', link: '/misc/interconnectconfig.md' },
                { text: 'Authority Shard', link: '/misc/authorityshard.md' }
            ]},
            { text: 'Packets', items: [
                { text: 'Messages', collapsed: true, items: [
                    {text: "Chat", link: '/packets/messages/chat'},
                    {text: "Entity Data", link: '/packets/messages/entitydata.md'},
                    {text: "Game Rule Data", link: '/packets/messages/gameruledata.md'},
                    {text: "Handshake", link: '/packets/messages/handshake.md'},
                    {text: "Handshake Respoce", link: '/packets/messages/handshakeresponce.md'},
                    {text: "Ping", link: '/packets/messages/ping.md'},
                    {text: "Player Data", link: '/packets/messages/playerdata.md'},
                    {text: "Presence Sync", link: "/packets/messages/presencesync.md"},
                    {text: "Presence Update", link: "/packets/messages/presenceupdate.md"},
                    {text: "Time", link: "/packets/messages/time.md"},
                    {text: "Transfer Ack", link:"/packets/messages/transferack.md"},
                    {text: "Transfer Query", link: "/packets/messages/transferquery.md"},
                    {text: "Weather", link: "/packets/messages/weather.md"}
                ]},
            ]},
        ],
    },
})
