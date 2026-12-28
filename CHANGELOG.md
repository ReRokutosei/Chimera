# Changelog

All notable changes to this project will be documented in this file. See [standard-version](https://github.com/conventional-changelog/standard-version) for commit guidelines.

## [1.7.0](https://github.com/ReRokutosei/Chimera/compare/v1.6.2...v1.7.0) (2026-12-28)


### Features

* **debug:** add debug-only demo mode with sample wallpapers ([845c063](https://github.com/ReRokutosei/Chimera/commit/845c0633d880ef22eb221c403a25ae48c85d2642))
* **mosaic:** add non-destructive mosaic editor phase 1 ([d34c4ef](https://github.com/ReRokutosei/Chimera/commit/d34c4efba0d47e643b5c3f21360a490e547dbd33))
* **mosaic:** add selection editing, loupe, and share intents ([f34a59b](https://github.com/ReRokutosei/Chimera/commit/f34a59bba85f31f3cdec2f6da48f0615b5e417d4))
* **picker:** split core module, overhaul UI, and add gestures and preview ([bd97ea8](https://github.com/ReRokutosei/Chimera/commit/bd97ea887b95dad9326e21cfe9cc7f8f4c131b83))
* **split:** extract standalone split grid preview card ([c75adef](https://github.com/ReRokutosei/Chimera/commit/c75adef5ba84721581a14853427fe71c7df3cd84))
* **ui:** add collapsible controls and slider-based cut config ([7a0592f](https://github.com/ReRokutosei/Chimera/commit/7a0592fff250d0400322bd01c1bea3f010b83af8))


### Bug Fixes

* **build:** match variant-scoped baseline profile task names ([93d35b3](https://github.com/ReRokutosei/Chimera/commit/93d35b3e30817672983bb2713dced04e47688a3e))
* **core:** harden bitmap lifecycle, concurrency, EXIF, and memory limits ([45e2a20](https://github.com/ReRokutosei/Chimera/commit/45e2a2060d6965b231fb0aec7a93895623c5dc5e))
* **deps:** update dependency androidx.activity:activity-compose to v1.13.1 ([#217](https://github.com/ReRokutosei/Chimera/issues/217)) ([b99709d](https://github.com/ReRokutosei/Chimera/commit/b99709d53289c1ebb51726332a073a07d05e87da))
* **deps:** update dependency androidx.core:core-ktx to v1.20.0 ([#216](https://github.com/ReRokutosei/Chimera/issues/216)) ([7548552](https://github.com/ReRokutosei/Chimera/commit/7548552c6fc0a16a6f2de3f1070e52486894d9bd))
* **mosaic,res:** rollback micro-drag on tap, guard auto-sample, and prune orphan string ([2c45db0](https://github.com/ReRokutosei/Chimera/commit/2c45db0f0d2d6c30c82938420a97600676097b60))
* **mosaic:** unify highlight mask layer and add erase target toggle ([34c21ee](https://github.com/ReRokutosei/Chimera/commit/34c21ee47d450a4bb48afd4bb19848d0b04b8e4e))
* **picker:** attach fast scroller drag only to visible thumb ([6cac318](https://github.com/ReRokutosei/Chimera/commit/6cac3187772606d316cd61e56559666fbab5b66a))
* **picker:** use LocalResources in picker dialog ([27b04a0](https://github.com/ReRokutosei/Chimera/commit/27b04a0665ea9ea4a2f81217b6c709ea37c6f132))
* **ui:** fix navigation, gesture bounds, contrast, and accessibility ([ea7c0ed](https://github.com/ReRokutosei/Chimera/commit/ea7c0ed76573fde8a914e3a1118c2297f354815d))
* **ui:** polish tablet workstation layout and mosaic empty state ([88b7b90](https://github.com/ReRokutosei/Chimera/commit/88b7b90a05355674707613c37d7055cb36564351))
* **ui:** refine empty state card and prevent English label clipping ([1f51148](https://github.com/ReRokutosei/Chimera/commit/1f5114822457214051abbb4cd7f9f87f9d5f7b85))
* **ui:** use sliding capsule indicator in floating nav bar ([eb4c5c9](https://github.com/ReRokutosei/Chimera/commit/eb4c5c92d0d5c5c3ce5affa0d4472e39823d856e))

### [1.6.2](https://github.com/ReRokutosei/Chimera/compare/v1.6.1...v1.6.2) (2026-12-09)


### Bug Fixes

* **build:** update compileSdk to 37.2 ([f81bd09](https://github.com/ReRokutosei/Chimera/commit/f81bd09a7a0f8c0e17926a8a63e2d35dc3c9490a))
* **deps:** update aboutlibraries to v15.3.0 ([#191](https://github.com/ReRokutosei/Chimera/issues/191)) ([2ebed2d](https://github.com/ReRokutosei/Chimera/commit/2ebed2d1a50b357550cd09eae96962f898b7a7e0))
* **deps:** update animation to v1.12.1 ([#174](https://github.com/ReRokutosei/Chimera/issues/174)) ([55537c1](https://github.com/ReRokutosei/Chimera/commit/55537c127dbafb809f2bfad4b8ffa8dc74f5ce87))
* **deps:** update animation to v1.13.0 ([#202](https://github.com/ReRokutosei/Chimera/issues/202)) ([06f8fa0](https://github.com/ReRokutosei/Chimera/commit/06f8fa0093fa3bc5d71d1c309ee2d546f4c3d71a))
* **deps:** update animation to v1.13.1 ([#206](https://github.com/ReRokutosei/Chimera/issues/206)) ([820fdac](https://github.com/ReRokutosei/Chimera/commit/820fdac3914bdb4aaf3412327bf2bd2a0755e892))
* **deps:** update dependency androidx.benchmark:benchmark-junit4 to v1.5.0 ([#175](https://github.com/ReRokutosei/Chimera/issues/175)) ([b2a7968](https://github.com/ReRokutosei/Chimera/commit/b2a796897ed0f822e1bf501627c85380bde2ed35))
* **deps:** update dependency androidx.compose:compose-bom to v2026.09.00 ([#181](https://github.com/ReRokutosei/Chimera/issues/181)) ([ed29587](https://github.com/ReRokutosei/Chimera/commit/ed29587670a2d4823f9adf4c179f01b58d3d284c))
* **deps:** update dependency androidx.compose:compose-bom to v2026.11.01 ([#203](https://github.com/ReRokutosei/Chimera/issues/203)) ([e69abf3](https://github.com/ReRokutosei/Chimera/commit/e69abf35db4fd5eac41dc7cbe07eca1678150270))
* **deps:** update dependency androidx.compose:compose-bom to v2026.12.00 ([#210](https://github.com/ReRokutosei/Chimera/issues/210)) ([30fdd88](https://github.com/ReRokutosei/Chimera/commit/30fdd88f99a9782d20aa7bc9de068125f37d8960))
* **deps:** update dependency androidx.compose.material3:material3 to v1.5.0 ([#200](https://github.com/ReRokutosei/Chimera/issues/200)) ([1050f67](https://github.com/ReRokutosei/Chimera/commit/1050f677d47279e6ac26ee4d127e8f315a1121c0))
* **deps:** update dependency androidx.compose.material3:material3 to v1.5.0-alpha28 ([#176](https://github.com/ReRokutosei/Chimera/issues/176)) ([066f872](https://github.com/ReRokutosei/Chimera/commit/066f8724058e6865c2a5d1f2c541950c8be9a474))
* **deps:** update dependency androidx.compose.material3:material3 to v1.5.0-alpha29 ([#183](https://github.com/ReRokutosei/Chimera/issues/183)) ([905ebf6](https://github.com/ReRokutosei/Chimera/commit/905ebf6048168f36d16a09f16ca5210d5e057360))
* **deps:** update dependency androidx.compose.material3:material3 to v1.5.0-beta01 ([#188](https://github.com/ReRokutosei/Chimera/issues/188)) ([2e5870b](https://github.com/ReRokutosei/Chimera/commit/2e5870b543d4b9891c154057119bfecb138abed2))
* **deps:** update dependency androidx.compose.material3:material3 to v1.5.0-beta02 ([#193](https://github.com/ReRokutosei/Chimera/issues/193)) ([4319a83](https://github.com/ReRokutosei/Chimera/commit/4319a83d60ec3536a62df11fa151c9953fee16c6))
* **deps:** update dependency androidx.compose.material3:material3 to v1.5.0-rc01 ([#196](https://github.com/ReRokutosei/Chimera/issues/196)) ([1cf6a00](https://github.com/ReRokutosei/Chimera/commit/1cf6a00577aafe866c12d363851190a28cb60a6d))
* **deps:** update dependency androidx.compose.ui:ui to v1.12.1 ([#177](https://github.com/ReRokutosei/Chimera/issues/177)) ([41eb674](https://github.com/ReRokutosei/Chimera/commit/41eb67460e481eec657ed49b58b42aec0604e55d))
* **deps:** update dependency androidx.compose.ui:ui to v1.13.0 ([#204](https://github.com/ReRokutosei/Chimera/issues/204)) ([c9b66ff](https://github.com/ReRokutosei/Chimera/commit/c9b66fff60ff421efaf1819596ea391832652e09))
* **deps:** update dependency androidx.compose.ui:ui to v1.13.1 ([#207](https://github.com/ReRokutosei/Chimera/issues/207)) ([ef8ab58](https://github.com/ReRokutosei/Chimera/commit/ef8ab5852403342ae1c22b28f0e508a6158f3f33))
* **deps:** update dependency androidx.core:core-ktx to v1.19.1 ([#184](https://github.com/ReRokutosei/Chimera/issues/184)) ([3885a96](https://github.com/ReRokutosei/Chimera/commit/3885a96a6c02c0a6f166b7a064b41a9589b49f11))
* **deps:** update dependency androidx.datastore:datastore-preferences to v1.3.0 ([#195](https://github.com/ReRokutosei/Chimera/issues/195)) ([e2a3d77](https://github.com/ReRokutosei/Chimera/commit/e2a3d775fda1847011cc39240d6bd467b9608733))
* **deps:** update dependency androidx.navigation:navigation-compose to v2.10.1 ([#178](https://github.com/ReRokutosei/Chimera/issues/178)) ([f016921](https://github.com/ReRokutosei/Chimera/commit/f01692134b600d238e255fa31b4862f0d0fd52ed))
* **deps:** update dependency androidx.navigation:navigation-compose to v2.10.2 ([#185](https://github.com/ReRokutosei/Chimera/issues/185)) ([7d29154](https://github.com/ReRokutosei/Chimera/commit/7d29154aaac21de2c0753c9b7b68bd2c015122cc))
* **deps:** update dependency androidx.test.uiautomator:uiautomator to v2.4.1 ([#197](https://github.com/ReRokutosei/Chimera/issues/197)) ([2e93668](https://github.com/ReRokutosei/Chimera/commit/2e936686beee0933305efac63557ab2fb8aedd63))
* **deps:** update dependency androidx.tracing:tracing to v2.0.2 ([#179](https://github.com/ReRokutosei/Chimera/issues/179)) ([68069f4](https://github.com/ReRokutosei/Chimera/commit/68069f44e487523701e34247b255e651d5295f79))
* **deps:** update dependency androidx.tracing:tracing to v2.0.3 ([#186](https://github.com/ReRokutosei/Chimera/issues/186)) ([7b34eea](https://github.com/ReRokutosei/Chimera/commit/7b34eea2cc7c77a88694dcace429f0dd6ec1784f))
* **deps:** update dependency androidx.tracing:tracing to v2.0.4 ([#190](https://github.com/ReRokutosei/Chimera/issues/190)) ([625862b](https://github.com/ReRokutosei/Chimera/commit/625862be4af2e6875f65c116979a71df7b57e9ac))
* **deps:** update dependency androidx.tracing:tracing to v2.0.5 ([#194](https://github.com/ReRokutosei/Chimera/issues/194)) ([3ecb301](https://github.com/ReRokutosei/Chimera/commit/3ecb30107e75645889501a8a8985e9d9338df145))
* **deps:** update dependency com.github.skydoves:colorpicker-compose to v1.3.0 ([#182](https://github.com/ReRokutosei/Chimera/issues/182)) ([1f713d4](https://github.com/ReRokutosei/Chimera/commit/1f713d42727da4ebe4c0d910aca1460745b8e1d7))
* **deps:** update dependency org.jetbrains.kotlinx:kotlinx-serialization-json to v1.12.0 ([#192](https://github.com/ReRokutosei/Chimera/issues/192)) ([0389c6e](https://github.com/ReRokutosei/Chimera/commit/0389c6ed9901de0de5aaafc8cd2c20e0827ca0db))
* **deps:** update dependency org.jetbrains.kotlinx:kotlinx-serialization-json to v1.13.0 ([#199](https://github.com/ReRokutosei/Chimera/issues/199)) ([9940150](https://github.com/ReRokutosei/Chimera/commit/99401506aafa50f208ef6168bce69acdd836a8e5))
* **deps:** update lifecycleruntimektx to v2.11.1 ([#201](https://github.com/ReRokutosei/Chimera/issues/201)) ([29a6105](https://github.com/ReRokutosei/Chimera/commit/29a6105ff6086b02f0c083f9124bd96324f98204))
* **picker:** add all-albums chip and toggle-off album filter ([7727ee7](https://github.com/ReRokutosei/Chimera/commit/7727ee75c9d26ffd58dd6bf72a970be118a6eb5a))
* **picker:** expand embedded picker dialog full-screen by default ([32acb79](https://github.com/ReRokutosei/Chimera/commit/32acb79503b594020d3efb30d788a05e0f4b6530))

### [1.6.1](https://github.com/ReRokutosei/Chimera/compare/v1.6.0...v1.6.1) (2026-08-30)


### Bug Fixes

* **cut:** prevent concurrent slice saves ([92491c1](https://github.com/ReRokutosei/Chimera/commit/92491c17bc85a9c5b050fd163b3e4156729efc4a))
* **images:** discard stale sort results ([c1db11e](https://github.com/ReRokutosei/Chimera/commit/c1db11e90a3db79f12ecd9708a2bc23744c99422))
* **lint:** resolve configuration-aware strings ([208dc7e](https://github.com/ReRokutosei/Chimera/commit/208dc7e1607d049d2291caf5f14e60099fd628ef))
* **preload:** remove endless settings collectors ([cf7fe0b](https://github.com/ReRokutosei/Chimera/commit/cf7fe0bdb9a2dd5a83bdd9ce704ef3811d08c292))
* **profile:** avoid stale welcome dialog node ([e11b355](https://github.com/ReRokutosei/Chimera/commit/e11b355de266745818e85cab231933ecb1e1b3ef))
* **release:** normalize semantic version tags ([8853bbd](https://github.com/ReRokutosei/Chimera/commit/8853bbdf842e238da880b4af4c1a1937b2a8fb5c))
* **settings:** migrate legacy cut presets ([621767a](https://github.com/ReRokutosei/Chimera/commit/621767aaf84aa8bc73ec3ef4e428a7fdbcb8196f))
* **share:** validate image encoding metadata ([adcc8c8](https://github.com/ReRokutosei/Chimera/commit/adcc8c872e534285f166315cdac6f29fd045aa64))
* **stitch:** cancel superseded processing jobs ([bcfada0](https://github.com/ReRokutosei/Chimera/commit/bcfada0e736ca508c10740bbc3c2f2b30098fead))
* **stitch:** preserve result bitmap ownership ([0861b09](https://github.com/ReRokutosei/Chimera/commit/0861b09fccb9115ba6e376ab333ee0841c58563c))
* **viewer:** recycle cancelled bitmap loads ([3a725b4](https://github.com/ReRokutosei/Chimera/commit/3a725b414a3c99e24b38fc3c5d5f2a0b2af8a31f))
* **workstation:** retain result after auto clear ([3d13b45](https://github.com/ReRokutosei/Chimera/commit/3d13b45a4e2a6dfa52936236d26c29f15253f3fb))

## [1.6.0](https://github.com/ReRokutosei/Chimera/compare/v1.5.1...v1.6.0) (2026-08-29)


### Features

* **cut:** add horizontal pager and prev/next navigation to cut preview ([f9fb45e](https://github.com/ReRokutosei/Chimera/commit/f9fb45e79759c7ecef095790469a2fd385332f0e))
* **cut:** add single image slice saving and clarify batch save actions ([9202ac6](https://github.com/ReRokutosei/Chimera/commit/9202ac6cf558f41e541d9efc7b194e386ccb41be))
* **split:** support 4 cut presets with exact integer segment distribution ([65a059b](https://github.com/ReRokutosei/Chimera/commit/65a059b7a58aec6cdc61179c700b945eac11f576))
* **ui:** add adaptive workstation layout and embedded settings ([16f5cdf](https://github.com/ReRokutosei/Chimera/commit/16f5cdff3778f8c5f50a9cc71cff3c9dee09269c))
* **viewer:** add sequence badges and result messages for X seamless split ([0800c8a](https://github.com/ReRokutosei/Chimera/commit/0800c8abf6226571c1f6c9a788692bc9c7de726f))


### Bug Fixes

* **deps:** update aboutlibraries to v15.1.1 ([#163](https://github.com/ReRokutosei/Chimera/issues/163)) ([a26fc2a](https://github.com/ReRokutosei/Chimera/commit/a26fc2a2c20c3ad4fb031ef6c98c7e31e7f0816c))
* **deps:** update animation to v1.12.0 ([#157](https://github.com/ReRokutosei/Chimera/issues/157)) ([c21dda8](https://github.com/ReRokutosei/Chimera/commit/c21dda838f8f17113a501db23d86cd9f48a38e7d))
* **deps:** update benchmarkmacro to v1.5.0-beta01 ([#150](https://github.com/ReRokutosei/Chimera/issues/150)) ([de0dd80](https://github.com/ReRokutosei/Chimera/commit/de0dd80cf7f58b315698d10c8b9854a057c604bb))
* **deps:** update benchmarkmacro to v1.5.0-rc01 ([#155](https://github.com/ReRokutosei/Chimera/issues/155)) ([8cf5b96](https://github.com/ReRokutosei/Chimera/commit/8cf5b964464f12138822a44de3991720a1badc12))
* **deps:** update benchmarkmacro to v1.5.0-rc02 ([#167](https://github.com/ReRokutosei/Chimera/issues/167)) ([2e3e7c3](https://github.com/ReRokutosei/Chimera/commit/2e3e7c3ca587dfe6416e7b3cadbf030abaab7cf0))
* **deps:** update dependency androidx.appcompat:appcompat to v1.8.0 ([#158](https://github.com/ReRokutosei/Chimera/issues/158)) ([5199328](https://github.com/ReRokutosei/Chimera/commit/5199328dbf64178120a405df235668dd9a082716))
* **deps:** update dependency androidx.compose:compose-bom to v2026.08.00 ([#159](https://github.com/ReRokutosei/Chimera/issues/159)) ([bcbdd4d](https://github.com/ReRokutosei/Chimera/commit/bcbdd4dccf90dd403f01431d4ba2b72e99bfa16a))
* **deps:** update dependency androidx.compose.material3:material3 to v1.5.0-alpha25 ([#151](https://github.com/ReRokutosei/Chimera/issues/151)) ([46c4264](https://github.com/ReRokutosei/Chimera/commit/46c426446f6e744346cc5929d4ee76596abac45e))
* **deps:** update dependency androidx.compose.material3:material3 to v1.5.0-alpha26 ([#156](https://github.com/ReRokutosei/Chimera/issues/156)) ([35bfa33](https://github.com/ReRokutosei/Chimera/commit/35bfa3338a34abc9f93ca7b063e46ae846e82e74))
* **deps:** update dependency androidx.compose.material3:material3 to v1.5.0-alpha27 ([#168](https://github.com/ReRokutosei/Chimera/issues/168)) ([1d1f4d0](https://github.com/ReRokutosei/Chimera/commit/1d1f4d0098a9894fc1c70a1cf35cfe725a060e33))
* **deps:** update dependency androidx.compose.ui:ui to v1.12.0 ([#160](https://github.com/ReRokutosei/Chimera/issues/160)) ([9a6ee78](https://github.com/ReRokutosei/Chimera/commit/9a6ee78933ba4da3dfe5543be9b58c7f6cb62430))
* **deps:** update dependency androidx.navigation:navigation-compose to v2.10.0 ([#169](https://github.com/ReRokutosei/Chimera/issues/169)) ([a42596b](https://github.com/ReRokutosei/Chimera/commit/a42596b0e4180077235fbf43e6b6772dee24d73f))
* **deps:** update dependency androidx.tracing:tracing to v2 ([#161](https://github.com/ReRokutosei/Chimera/issues/161)) ([1f04424](https://github.com/ReRokutosei/Chimera/commit/1f04424e0475bd1106a5d218fac542f328228d38))
* **i18n:** externalize hardcoded strings in canvas, privacy policy and log copying ([bdf23d1](https://github.com/ReRokutosei/Chimera/commit/bdf23d1399b54396fb86d646247ecee48603075b))

### [1.5.1](https://github.com/ReRokutosei/Chimera/compare/v1.5.0...v1.5.1) (2026-07-18)


### Features

* **picker:** restore embedded picker media access ([4f2ff95](https://github.com/ReRokutosei/Chimera/commit/4f2ff9505ad88e9a0076488fb4433bdb6e2c7a3a))

## [1.5.0](https://github.com/ReRokutosei/Chimera/compare/v1.4.0...v1.5.0) (2026-07-18)


### Features

* flag high-memory stitch estimates ([3fbea19](https://github.com/ReRokutosei/Chimera/commit/3fbea1939c0e64936e7e2328d044e648a389b97c))


### Bug Fixes

* **deps:** update aboutlibraries to v14.2.1 ([#112](https://github.com/ReRokutosei/Chimera/issues/112)) ([9187db7](https://github.com/ReRokutosei/Chimera/commit/9187db7e7ccc5739532a895c99ee1270ce1b2694))
* **deps:** update aboutlibraries to v15 ([#136](https://github.com/ReRokutosei/Chimera/issues/136)) ([8cdd6b9](https://github.com/ReRokutosei/Chimera/commit/8cdd6b9f7fe45e66ce3e244199bf539dfe6882a7))
* **deps:** update animation to v1.11.1 ([#116](https://github.com/ReRokutosei/Chimera/issues/116)) ([22ac1a6](https://github.com/ReRokutosei/Chimera/commit/22ac1a626e29a198fee7bab7db3afd296d487670))
* **deps:** update animation to v1.11.2 ([#123](https://github.com/ReRokutosei/Chimera/issues/123)) ([cd755f8](https://github.com/ReRokutosei/Chimera/commit/cd755f8e9e14c3c6da8f70fb152b8c8d22dc5778))
* **deps:** update animation to v1.11.3 ([#129](https://github.com/ReRokutosei/Chimera/issues/129)) ([1d3848c](https://github.com/ReRokutosei/Chimera/commit/1d3848c30320abf06cc21317e128fd907c009f6c))
* **deps:** update colorpickercompose to v1.2.0 ([#128](https://github.com/ReRokutosei/Chimera/issues/128)) ([11d8833](https://github.com/ReRokutosei/Chimera/commit/11d8833ba065aea80dcdfbf792da11a86272ca1b))
* **deps:** update composebom to v2026.06.00 ([#131](https://github.com/ReRokutosei/Chimera/issues/131)) ([366a464](https://github.com/ReRokutosei/Chimera/commit/366a4641d1486f91d830395f8f8dafd95bc2a6c3))
* **deps:** update corektx to v1.19.0 ([#127](https://github.com/ReRokutosei/Chimera/issues/127)) ([be29660](https://github.com/ReRokutosei/Chimera/commit/be2966097dbb762db925ac3c99d5292fbe6a5af1))
* **deps:** update dependency androidx.benchmark:benchmark-macro-junit4 to v1.5.0-alpha06 ([#117](https://github.com/ReRokutosei/Chimera/issues/117)) ([9d6ca93](https://github.com/ReRokutosei/Chimera/commit/9d6ca93e29962acfa31d61c8799dfd60403dd447))
* **deps:** update dependency androidx.benchmark:benchmark-macro-junit4 to v1.5.0-alpha07 ([#138](https://github.com/ReRokutosei/Chimera/issues/138)) ([2eca1f8](https://github.com/ReRokutosei/Chimera/commit/2eca1f89c214e41347f627140b11d47f65a486ba))
* **deps:** update dependency androidx.compose:compose-bom to v2026.05.00 ([#120](https://github.com/ReRokutosei/Chimera/issues/120)) ([4342a3b](https://github.com/ReRokutosei/Chimera/commit/4342a3b4ba4bbf1a55bf11940ade61e494efbda5))
* **deps:** update dependency androidx.compose:compose-bom to v2026.05.01 ([#124](https://github.com/ReRokutosei/Chimera/issues/124)) ([a2e5cf0](https://github.com/ReRokutosei/Chimera/commit/a2e5cf03d024cf5943db13a1a7ecde43df6e2080))
* **deps:** update dependency androidx.compose:compose-bom to v2026.06.01 ([#139](https://github.com/ReRokutosei/Chimera/issues/139)) ([e5adb56](https://github.com/ReRokutosei/Chimera/commit/e5adb56e3a08c2bd1b392fc20f63a5083a953987))
* **deps:** update dependency androidx.compose.animation:animation-core to v1.11.4 ([#140](https://github.com/ReRokutosei/Chimera/issues/140)) ([b482a74](https://github.com/ReRokutosei/Chimera/commit/b482a743de5672bf4f5f1c944266f081360915bf))
* **deps:** update dependency androidx.compose.material3:material3 to v1.5.0-alpha23 ([#141](https://github.com/ReRokutosei/Chimera/issues/141)) ([1f438a9](https://github.com/ReRokutosei/Chimera/commit/1f438a97a951d1914f251b995a8e87b588af7606))
* **deps:** update dependency androidx.compose.material3:material3 to v1.5.0-alpha24 ([#147](https://github.com/ReRokutosei/Chimera/issues/147)) ([0fea767](https://github.com/ReRokutosei/Chimera/commit/0fea767cbeea2e2e547b35e2fa14795ff5ec812c))
* **deps:** update dependency androidx.compose.ui:ui to v1.11.1 ([#119](https://github.com/ReRokutosei/Chimera/issues/119)) ([a1b44df](https://github.com/ReRokutosei/Chimera/commit/a1b44dfa2de703947575377f05ca77c3070b68c7))
* **deps:** update dependency androidx.compose.ui:ui to v1.11.2 ([#125](https://github.com/ReRokutosei/Chimera/issues/125)) ([79717ae](https://github.com/ReRokutosei/Chimera/commit/79717ae35e822e232ee066514edaf7420733a848))
* **deps:** update dependency androidx.compose.ui:ui to v1.11.4 ([#142](https://github.com/ReRokutosei/Chimera/issues/142)) ([6ed65e0](https://github.com/ReRokutosei/Chimera/commit/6ed65e004327810afe48cef28f8639b352aaff64))
* **deps:** update dependency androidx.test.uiautomator:uiautomator to v2.4.0 ([#143](https://github.com/ReRokutosei/Chimera/issues/143)) ([2dcb1cc](https://github.com/ReRokutosei/Chimera/commit/2dcb1cc7ece764094b16e754ed34e84938fcfdee))
* **deps:** update dependency com.github.skydoves:colorpicker-compose to v1.1.4 ([#113](https://github.com/ReRokutosei/Chimera/issues/113)) ([d3cf270](https://github.com/ReRokutosei/Chimera/commit/d3cf270b726d23db28000de9d6ebfa301a24da1b))
* **deps:** update kotlinx-coroutines monorepo to v1.11.0 ([#121](https://github.com/ReRokutosei/Chimera/issues/121)) ([b485065](https://github.com/ReRokutosei/Chimera/commit/b485065c04b855c8a744297f88efbfd806a1fff7))
* **deps:** update lifecycleruntimektx to v2.11.0 ([#132](https://github.com/ReRokutosei/Chimera/issues/132)) ([b8e9560](https://github.com/ReRokutosei/Chimera/commit/b8e9560add9a7ffd5def0fd2240457bc2d1d1a69))
* **deps:** update material3alpha to v1.5.0-alpha22 ([#118](https://github.com/ReRokutosei/Chimera/issues/118)) ([284b59a](https://github.com/ReRokutosei/Chimera/commit/284b59aebdc9ff0a4d70455fa283083fb6418f03))
* **deps:** update materialdesign to v1.14.0 ([#122](https://github.com/ReRokutosei/Chimera/issues/122)) ([08a00f6](https://github.com/ReRokutosei/Chimera/commit/08a00f666f072547e9de99688c636c32c989d807))
* **deps:** update ui to v1.11.3 ([#130](https://github.com/ReRokutosei/Chimera/issues/130)) ([e4ccb0c](https://github.com/ReRokutosei/Chimera/commit/e4ccb0c0b238e09d29c27a49db1499594e2e3256))
* resolve actionable inspection findings ([68b3236](https://github.com/ReRokutosei/Chimera/commit/68b323609f721bb836794c72729694a84f7f69b6))
* resolve deprecation warnings and reformat-induced compile errors ([d1b2b37](https://github.com/ReRokutosei/Chimera/commit/d1b2b37de7f473196187ab6da8baf0f665a2fc73))
* resolve IDE inspection warnings across the project ([49bbd40](https://github.com/ReRokutosei/Chimera/commit/49bbd40a30461452a7498caeeb799e2a4763e4de))

## [1.4.0](https://github.com/ReRokutosei/Chimera/compare/v1.3.0...v1.4.0) (2026-04-28)


### Features

* 图片间隔填充色支持自定义 ([74a3019](https://github.com/ReRokutosei/Chimera/commit/74a3019b65a9b7ebab4da25d9697dc3975a35aa0))
* 新增九/四宫格切割模式 ([13bdddb](https://github.com/ReRokutosei/Chimera/commit/13bdddb66cc8e2735c63bb0b3e5f0e614075e28f))


### Bug Fixes

* 解决 lint 报错 ([066df24](https://github.com/ReRokutosei/Chimera/commit/066df24eb0a1f88e92e4ce79cc6c1cf8051ec11d))
* **deps:** update aboutlibraries to v14 ([#96](https://github.com/ReRokutosei/Chimera/issues/96)) ([0f6e72d](https://github.com/ReRokutosei/Chimera/commit/0f6e72de326bba96b55994c2416bcb2ff8033154))
* **deps:** update animation to v1.11.0 ([#107](https://github.com/ReRokutosei/Chimera/issues/107)) ([9a127a0](https://github.com/ReRokutosei/Chimera/commit/9a127a01e6efe4f651955af799ad47674164dd97))
* **deps:** update dependency androidx.benchmark:benchmark-macro-junit4 to v1.5.0-alpha04 ([#84](https://github.com/ReRokutosei/Chimera/issues/84)) ([e4ad7cc](https://github.com/ReRokutosei/Chimera/commit/e4ad7cc9a568cb57f2f29955f9a063a93ec718f7))
* **deps:** update dependency androidx.benchmark:benchmark-macro-junit4 to v1.5.0-alpha05 ([#90](https://github.com/ReRokutosei/Chimera/issues/90)) ([d37b405](https://github.com/ReRokutosei/Chimera/commit/d37b40532464af60a34cd6b1843cfe0faac1547d))
* **deps:** update dependency androidx.compose:compose-bom to v2026.03.01 ([#91](https://github.com/ReRokutosei/Chimera/issues/91)) ([6782e12](https://github.com/ReRokutosei/Chimera/commit/6782e1276c34cc216415f08842b9c10388d696b4))
* **deps:** update dependency androidx.compose:compose-bom to v2026.04.01 ([#108](https://github.com/ReRokutosei/Chimera/issues/108)) ([e27fe3d](https://github.com/ReRokutosei/Chimera/commit/e27fe3d177a18dd4a23479ee01314467d2a0417d))
* **deps:** update dependency androidx.compose.animation:animation to v1.10.6 ([#92](https://github.com/ReRokutosei/Chimera/issues/92)) ([0594a3b](https://github.com/ReRokutosei/Chimera/commit/0594a3b14df8eeaf3292201d26981593f3b7052b))
* **deps:** update dependency androidx.compose.material3:material3 to v1.5.0-alpha16 ([#93](https://github.com/ReRokutosei/Chimera/issues/93)) ([6b58fbf](https://github.com/ReRokutosei/Chimera/commit/6b58fbf3231128de5c272036437b7d9024d56391))
* **deps:** update dependency androidx.compose.material3:material3 to v1.5.0-alpha17 ([#97](https://github.com/ReRokutosei/Chimera/issues/97)) ([cf3873d](https://github.com/ReRokutosei/Chimera/commit/cf3873d9c6800a35b49880f79fef35c58674a188))
* **deps:** update dependency androidx.compose.material3:material3 to v1.5.0-alpha18 ([#105](https://github.com/ReRokutosei/Chimera/issues/105)) ([521935a](https://github.com/ReRokutosei/Chimera/commit/521935ae10c500ddb6d3274a9d0687563d3906ec))
* **deps:** update dependency androidx.compose.ui:ui to v1.10.6 ([#94](https://github.com/ReRokutosei/Chimera/issues/94)) ([a2989e0](https://github.com/ReRokutosei/Chimera/commit/a2989e0c3fafb2885655b3dd1108e5f87e40eebe))
* **deps:** update dependency androidx.compose.ui:ui to v1.11.0 ([#109](https://github.com/ReRokutosei/Chimera/issues/109)) ([eddb255](https://github.com/ReRokutosei/Chimera/commit/eddb255a1d3ed40d10e73fa051a38ec8f989f54e))
* **deps:** update dependency androidx.navigation:navigation-compose to v2.9.8 ([#106](https://github.com/ReRokutosei/Chimera/issues/106)) ([b1ef897](https://github.com/ReRokutosei/Chimera/commit/b1ef897bf4c5e79e6dee3812f3de9d2587ad7e7a))
* **deps:** update dependency androidx.test:runner to v1.7.0 ([#85](https://github.com/ReRokutosei/Chimera/issues/85)) ([1cb1b13](https://github.com/ReRokutosei/Chimera/commit/1cb1b1395199f7fdad5c60b5fc96e7593220908c))
* **deps:** update dependency androidx.test.ext:junit to v1.3.0 ([#86](https://github.com/ReRokutosei/Chimera/issues/86)) ([d8c2550](https://github.com/ReRokutosei/Chimera/commit/d8c255092ea2bd73afe64af7a8f9bd64f9373665))
* **deps:** update dependency org.jetbrains.kotlinx:kotlinx-serialization-json to v1.11.0 ([#98](https://github.com/ReRokutosei/Chimera/issues/98)) ([d181766](https://github.com/ReRokutosei/Chimera/commit/d1817663b3dcb3e5ce256f9c5ab79e2fd6700b2f))
* **deps:** update dependency sh.calvin.reorderable:reorderable to v3.1.0 ([#103](https://github.com/ReRokutosei/Chimera/issues/103)) ([e01a0dd](https://github.com/ReRokutosei/Chimera/commit/e01a0dd30d239cea0c3f4b6698d77f87b894832d))

## [1.3.0](https://github.com/ReRokutosei/Chimera/compare/v1.2.1-alpha.1...v1.3.0) (2026-03-18)


### Features

* 新增拼接前的图片列表方向设置 ([6ae1dea](https://github.com/ReRokutosei/Chimera/commit/6ae1deabec4be3c132ab51283913433d876c1505))


### Bug Fixes

* **deps:** update animation to v1.10.5 ([#73](https://github.com/ReRokutosei/Chimera/issues/73)) ([8329fe4](https://github.com/ReRokutosei/Chimera/commit/8329fe46177dd9d6cec8bd9c14f0f85758651243))
* **deps:** update dependency androidx.activity:activity-compose to v1.13.0 ([#75](https://github.com/ReRokutosei/Chimera/issues/75)) ([6b86ea6](https://github.com/ReRokutosei/Chimera/commit/6b86ea6e8b348cc48e6adbb2d662e2e67f4d9c76))
* **deps:** update dependency androidx.compose:compose-bom to v2026.02.01 ([#69](https://github.com/ReRokutosei/Chimera/issues/69)) ([a15c844](https://github.com/ReRokutosei/Chimera/commit/a15c84460936ad765088aa4466c5fdb03e5367f5))
* **deps:** update dependency androidx.compose:compose-bom to v2026.03.00 ([#76](https://github.com/ReRokutosei/Chimera/issues/76)) ([d052106](https://github.com/ReRokutosei/Chimera/commit/d0521066b50e5ddd3aa9a20fb27d12c3bd8c379e))
* **deps:** update dependency androidx.compose.animation:animation to v1.10.4 ([#66](https://github.com/ReRokutosei/Chimera/issues/66)) ([6899da4](https://github.com/ReRokutosei/Chimera/commit/6899da473a3ca55a063b6f915fdbc7cbf8c91d54))
* **deps:** update dependency androidx.compose.material3:material3 to v1.5.0-alpha15 ([#67](https://github.com/ReRokutosei/Chimera/issues/67)) ([bc2bd8b](https://github.com/ReRokutosei/Chimera/commit/bc2bd8b6f9e6ad223acaff1ab40cc65426697f54))
* **deps:** update dependency androidx.compose.ui:ui to v1.10.4 ([#68](https://github.com/ReRokutosei/Chimera/issues/68)) ([abcbd7f](https://github.com/ReRokutosei/Chimera/commit/abcbd7f837f2c9e28d270014ad31bbd6a736960d))
* **deps:** update dependency androidx.compose.ui:ui to v1.10.5 ([#74](https://github.com/ReRokutosei/Chimera/issues/74)) ([0f3dc72](https://github.com/ReRokutosei/Chimera/commit/0f3dc72bbfea821d97beda69f1cd28277adf5dbc))
* **deps:** update dependency androidx.core:core-ktx to v1.18.0 ([#77](https://github.com/ReRokutosei/Chimera/issues/77)) ([0329747](https://github.com/ReRokutosei/Chimera/commit/032974702819e13c699e65f517fdfd2267732bd1))
* **deps:** update dependency androidx.datastore:datastore-preferences to v1.2.1 ([#79](https://github.com/ReRokutosei/Chimera/issues/79)) ([d229d44](https://github.com/ReRokutosei/Chimera/commit/d229d44abd0d091ecd48817699d95b04f10b0366))

### [1.2.1-alpha.1](https://github.com/ReRokutosei/Chimera/compare/v1.2.0...v1.2.1-alpha.1) (2026-02-23)

## [1.2.0](https://github.com/ReRokutosei/Chimera/compare/v1.1.0...v1.2.0) (2026-02-23)


### Features

* **carousel:** 支持方向切换与外层滚动弱化 ([b9c9aa5](https://github.com/ReRokutosei/Chimera/commit/b9c9aa5ed7e1a6fe05761abd586ea8b250e40375))
* **main:** 添加一键自动排序 ([3f9847d](https://github.com/ReRokutosei/Chimera/commit/3f9847decc216a5d8568e09a45c65027dbbedc80))
* **main:** 优化排序浮层交互与多语言文案 ([75c4e71](https://github.com/ReRokutosei/Chimera/commit/75c4e7154582beee86781baa3f716fd85e642ce6))


### Bug Fixes

* **deps:** update animation to v1.10.3 ([#58](https://github.com/ReRokutosei/Chimera/issues/58)) ([0b34852](https://github.com/ReRokutosei/Chimera/commit/0b34852733d359ab0e11aca181d16a194dd2267b))
* **deps:** update dependency androidx.activity:activity-compose to v1.12.4 ([#59](https://github.com/ReRokutosei/Chimera/issues/59)) ([0741baf](https://github.com/ReRokutosei/Chimera/commit/0741bafcc1baa5cb7a184f00639fbad6842885e9))
* **deps:** update dependency androidx.compose:compose-bom to v2026.02.00 ([#62](https://github.com/ReRokutosei/Chimera/issues/62)) ([11c3e97](https://github.com/ReRokutosei/Chimera/commit/11c3e97377a929faff4430ac1e22ba3c784473e8))
* **deps:** update dependency androidx.compose.material3:material3 to v1.5.0-alpha14 ([#60](https://github.com/ReRokutosei/Chimera/issues/60)) ([3762294](https://github.com/ReRokutosei/Chimera/commit/3762294b57ec02903923e862a95a24bc3abc0ca8))
* **deps:** update dependency androidx.compose.ui:ui to v1.10.3 ([#61](https://github.com/ReRokutosei/Chimera/issues/61)) ([e5c6185](https://github.com/ReRokutosei/Chimera/commit/e5c61854d3866e9819d73ce1d2abaaf7e166a4e1))
* **engine:** 修复叠加模式判定不一致 ([1dfc99d](https://github.com/ReRokutosei/Chimera/commit/1dfc99ddd155c434c65daa004179cbdb4123f067))
* **memory:** 修复缩放中间位图未回收 ([95eb72e](https://github.com/ReRokutosei/Chimera/commit/95eb72ebc711e8b4065cebddcdca377acb882133))
* **stitch:** 修复叠加裁剪越界崩溃 ([c35108f](https://github.com/ReRokutosei/Chimera/commit/c35108fd2b18de081f0d43597a072c8502d077b3))
* **viewmodel:** 修复分辨率校验结果竞态 ([5fc6586](https://github.com/ReRokutosei/Chimera/commit/5fc6586feec7f3e782e8614884f179f855ad74a1))

## [1.1.0](https://github.com/ReRokutosei/Chimera/compare/v1.0.3...v1.1.0) (2026-02-09)


### Bug Fixes

* 修复 EXIF 方向导致的拼接旋转问题 ([#57](https://github.com/ReRokutosei/Chimera/issues/57)) ([beff441](https://github.com/ReRokutosei/Chimera/commit/beff441a28d8d254db471df8abc1d98ebc29bd69))
* **deps:** update animation to v1.10.2 ([#50](https://github.com/ReRokutosei/Chimera/issues/50)) ([ba19a18](https://github.com/ReRokutosei/Chimera/commit/ba19a18c77c7f64ea4c86d35de24687c6634eca4))
* **deps:** update dependency androidx.activity:activity-compose to v1.12.3 ([#55](https://github.com/ReRokutosei/Chimera/issues/55)) ([95638be](https://github.com/ReRokutosei/Chimera/commit/95638be6e7ad4ddcd43f5b6264180ec81ba98d9d))
* **deps:** update dependency androidx.compose:compose-bom to v2026.01.01 ([#51](https://github.com/ReRokutosei/Chimera/issues/51)) ([1b19d9e](https://github.com/ReRokutosei/Chimera/commit/1b19d9e3d4a336e50ffe0ccce7f33c1a6e87a4d9))
* **deps:** update dependency androidx.compose.material3:material3 to v1.5.0-alpha13 ([#52](https://github.com/ReRokutosei/Chimera/issues/52)) ([81b2b1e](https://github.com/ReRokutosei/Chimera/commit/81b2b1ee9b07fc22e0ef2fc40b562e78dd7cb3a4))
* **deps:** update dependency androidx.compose.ui:ui to v1.10.2 ([#53](https://github.com/ReRokutosei/Chimera/issues/53)) ([7a69ecc](https://github.com/ReRokutosei/Chimera/commit/7a69ecc280bad49a5ddda76f888657a7cfbe81d9))
* **deps:** update dependency androidx.navigation:navigation-compose to v2.9.7 ([#49](https://github.com/ReRokutosei/Chimera/issues/49)) ([4d80265](https://github.com/ReRokutosei/Chimera/commit/4d802650c76d69a2cd8e18ee992b238b9f1c9e84))
* **deps:** update dependency org.jetbrains.kotlinx:kotlinx-serialization-json to v1.10.0 ([#48](https://github.com/ReRokutosei/Chimera/issues/48)) ([ab9f85a](https://github.com/ReRokutosei/Chimera/commit/ab9f85aa86a921bccbe347894736adab92d58792))

### [1.0.3](https://github.com/ReRokutosei/Chimera/compare/v1.0.2...v1.0.3) (2026-01-16)

### [1.0.2](https://github.com/ReRokutosei/Chimera/compare/v1.0.1...v1.0.2) (2026-01-15)


### Bug Fixes

* **deps:** update aboutlibraries to v13.2.1 ([#40](https://github.com/ReRokutosei/Chimera/issues/40)) ([27d27a1](https://github.com/ReRokutosei/Chimera/commit/27d27a11c07e30b30ad0f6833367cca6ed6f60d6))
* **deps:** update animation to v1.10.0 ([#32](https://github.com/ReRokutosei/Chimera/issues/32)) ([d434f6c](https://github.com/ReRokutosei/Chimera/commit/d434f6c8374dfa3c1bcf32d2720a784ae0428d9a))
* **deps:** update animation to v1.9.5 ([#22](https://github.com/ReRokutosei/Chimera/issues/22)) ([18b6a5c](https://github.com/ReRokutosei/Chimera/commit/18b6a5c6a2fe38bec704684c1df27444eed840b1))
* **deps:** update dependency androidx.activity:activity-compose to v1.12.1 ([#30](https://github.com/ReRokutosei/Chimera/issues/30)) ([8694c99](https://github.com/ReRokutosei/Chimera/commit/8694c99872a6b37a20bb2ad60a44de0c997b8140))
* **deps:** update dependency androidx.activity:activity-compose to v1.12.2 ([#37](https://github.com/ReRokutosei/Chimera/issues/37)) ([190d222](https://github.com/ReRokutosei/Chimera/commit/190d222a2361c99c8d3bfb714190fc68e3cea969))
* **deps:** update dependency androidx.compose:compose-bom to v2025.11.01 ([#20](https://github.com/ReRokutosei/Chimera/issues/20)) ([abe877b](https://github.com/ReRokutosei/Chimera/commit/abe877bea7211fe029ee826b2b2271554b9d2bfa))
* **deps:** update dependency androidx.compose:compose-bom to v2025.12.00 ([#33](https://github.com/ReRokutosei/Chimera/issues/33)) ([c668753](https://github.com/ReRokutosei/Chimera/commit/c6687536bcd7e43ebf020a5ab3d80aecd788cee4))
* **deps:** update dependency androidx.compose:compose-bom to v2025.12.01 ([#38](https://github.com/ReRokutosei/Chimera/issues/38)) ([f59b6a7](https://github.com/ReRokutosei/Chimera/commit/f59b6a747c209f1c3b9d5ee726d0ccaf5e321b07))
* **deps:** update dependency androidx.compose:compose-bom to v2026 ([#44](https://github.com/ReRokutosei/Chimera/issues/44)) ([490149e](https://github.com/ReRokutosei/Chimera/commit/490149ed60a0c6ca1bca64bdf8eced42ef55e1fb))
* **deps:** update dependency androidx.compose.animation:animation to v1.10.1 ([#41](https://github.com/ReRokutosei/Chimera/issues/41)) ([2f40d3a](https://github.com/ReRokutosei/Chimera/commit/2f40d3a42861a0ef5273def1e8ae2cc9650f9ff5))
* **deps:** update dependency androidx.compose.animation:animation to v1.9.5 ([#23](https://github.com/ReRokutosei/Chimera/issues/23)) ([e82a36c](https://github.com/ReRokutosei/Chimera/commit/e82a36c13c73672dcfdd14856cdd72e132d05a25))
* **deps:** update dependency androidx.compose.animation:animation-core to v1.9.5 ([#24](https://github.com/ReRokutosei/Chimera/issues/24)) ([e7fbb0a](https://github.com/ReRokutosei/Chimera/commit/e7fbb0a7a677aa4c7711e967e670db56392d33aa))
* **deps:** update dependency androidx.compose.material3:material3 to v1.5.0-alpha09 ([#25](https://github.com/ReRokutosei/Chimera/issues/25)) ([87adf5a](https://github.com/ReRokutosei/Chimera/commit/87adf5afdb3d4a094bd8ae5a7f0a26475d365a5f))
* **deps:** update dependency androidx.compose.material3:material3 to v1.5.0-alpha10 ([#31](https://github.com/ReRokutosei/Chimera/issues/31)) ([03c6a88](https://github.com/ReRokutosei/Chimera/commit/03c6a88c13ef54b031a655d836cb41c569a5675a))
* **deps:** update dependency androidx.compose.material3:material3 to v1.5.0-alpha11 ([#39](https://github.com/ReRokutosei/Chimera/issues/39)) ([7755580](https://github.com/ReRokutosei/Chimera/commit/7755580f88e36ddb773060b4a6b0b25782b8aa90))
* **deps:** update dependency androidx.compose.material3:material3 to v1.5.0-alpha12 ([#42](https://github.com/ReRokutosei/Chimera/issues/42)) ([7f8b60e](https://github.com/ReRokutosei/Chimera/commit/7f8b60e452cb03a2ad9e10f0bda4335c719ad72d))
* **deps:** update dependency androidx.compose.ui:ui to v1.10.0 ([#34](https://github.com/ReRokutosei/Chimera/issues/34)) ([9b3b762](https://github.com/ReRokutosei/Chimera/commit/9b3b7626f858a3ff08847398ebaa434cdd55aea0))
* **deps:** update dependency androidx.compose.ui:ui to v1.10.1 ([#43](https://github.com/ReRokutosei/Chimera/issues/43)) ([b03576b](https://github.com/ReRokutosei/Chimera/commit/b03576b44ada24f619273afb1f31a2d65ef2631c))
* **deps:** update dependency androidx.lifecycle:lifecycle-runtime-ktx to v2.10.0 ([#21](https://github.com/ReRokutosei/Chimera/issues/21)) ([6b0cf2f](https://github.com/ReRokutosei/Chimera/commit/6b0cf2f335b5854d56878389353bf045edcd866f))

### [1.0.1](https://github.com/ReRokutosei/Chimera/compare/v1.0.0...v1.0.1) (2025-11-10)


### Bug Fixes

* 修复Bitmap回收后访问属性的问题 ([6010493](https://github.com/ReRokutosei/Chimera/commit/6010493a11076ade9193de05dd941b82f1c061cf))

## 1.0.0 (2025-11-04)


### Features

* 添加项目源码 ([5cb511d](https://github.com/ReRokutosei/Chimera/commit/5cb511d41ada9b48feb821596e7ed4a26cd759bd))
