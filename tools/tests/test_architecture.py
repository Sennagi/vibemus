import unittest
from pathlib import Path

from tools.check_architecture import PACKAGE_PATH, STAR_IMPORT, visible_code, violations


def findings(path, source):
    return list(violations(PACKAGE_PATH / path, visible_code(source)))


class ArchitectureTest(unittest.TestCase):
    def test_alias_import_and_multiline_qualified_use_report_the_source_line(self):
        source = """package com.sennagiapp.mgaide.data.library
import com.sennagiapp.mgaide.ui.settings.TestRule as Filter
val profile = com.sennagiapp.mgaide
    .viewmodel.Profile()
"""
        self.assertEqual([2, 3], [line for line, _ in findings("data/library/Rule.kt", source)])

    def test_comments_and_literals_do_not_hide_a_real_dependency(self):
        source = '''package com.sennagiapp.mgaide.download
val mime = "audio/*"
/* outer /* nested */ com.sennagiapp.mgaide.viewmodel.VM */
val example = """com.sennagiapp.mgaide.ui.Example"""
val label = "${com.sennagiapp.mgaide.ui.Label.text}"
'''
        self.assertEqual([5], [line for line, _ in findings("download/File.kt", source)])

    def test_sync_uses_its_contract_and_models(self):
        source = """package com.sennagiapp.mgaide.viewmodel.sync
import com.sennagiapp.mgaide.viewmodel.MvWebDavSyncEnvelope
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
"""
        self.assertEqual([3], [line for line, _ in findings("viewmodel/sync/Sync.kt", source)])

    def test_package_must_match_directory(self):
        self.assertTrue(findings("data/library/Model.kt", "package com.sennagiapp.mgaide.ui"))
        self.assertFalse(findings("data/library/Model.kt", "package com.sennagiapp.mgaide.data.library"))

    def test_ui_accepts_the_shared_vm_and_rejects_a_page_instance(self):
        source = """package com.sennagiapp.mgaide.ui.home
import com.sennagiapp.mgaide.viewmodel.MusicViewModel as MusicVm
val shared = app.sharedMusicViewModel
val copy = viewModel<MusicVm>()
val another: MusicVm = viewModel()
"""
        self.assertEqual([4, 5], [line for line, _ in findings("ui/home/State.kt", source)])

    def test_vm_can_call_the_owner_without_copying_its_implementation(self):
        source = """package com.sennagiapp.mgaide.viewmodel
fun refresh() = favorites.loadFavorites()
private fun loadFavorites() {}
"""
        self.assertEqual([3], [line for line, _ in findings("viewmodel/MusicViewModel.kt", source)])

    def test_playback_controls_have_a_one_way_dependency(self):
        owner = """package com.sennagiapp.mgaide.viewmodel.playback
import com.sennagiapp.mgaide.viewmodel.MusicViewModel as Host
"""
        self.assertEqual([2], [line for line, _ in findings("viewmodel/playback/Control.kt", owner)])
        facade = """package com.sennagiapp.mgaide.viewmodel
fun playNext() = playback.playNext()
private fun setupControllerListener() {}
"""
        self.assertEqual([3], [line for line, _ in findings("viewmodel/MusicViewModel.kt", facade)])

    def test_account_owns_the_session_and_can_signal_sync(self):
        owner = """package com.sennagiapp.mgaide.viewmodel.account
import com.sennagiapp.mgaide.viewmodel.sync.AccountSyncActions
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
"""
        self.assertEqual([3], [line for line, _ in findings("viewmodel/account/Session.kt", owner)])
        facade = """package com.sennagiapp.mgaide.viewmodel
fun requestLogout() = account.requestLogout()
private fun applyLoggedInProfile() {}
"""
        self.assertEqual([3], [line for line, _ in findings("viewmodel/MusicViewModel.kt", facade)])

    def test_feature_packages_can_share_the_index_without_importing_the_facade(self):
        source = """package com.sennagiapp.mgaide.viewmodel.library
import com.sennagiapp.mgaide.viewmodel.MusicLibraryIndex
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
"""
        self.assertEqual([3], [line for line, _ in findings("viewmodel/library/Catalog.kt", source)])

    def test_misplaced_app_file_is_checked_outside_the_app_directory(self):
        code = "package com.sennagiapp.mgaide.data\nimport com.sennagiapp.mgaide.ui.home.HomeScreen"
        errors = list(violations(Path("Misc.kt"), visible_code(code)))
        self.assertEqual([1, 2], [line for line, _ in errors])
        self.assertEqual([], list(violations(Path("top/Library.kt"), "package top")))

    def test_activity_delegate_factory_alias_and_application_owner(self):
        source = """package com.sennagiapp.mgaide
import androidx.lifecycle.viewmodel.compose.viewModel as pageVm
val vm: MusicViewModel by viewModels()
val another = pageVm<MusicViewModel>()
"""
        self.assertEqual([3, 4], [line for line, _ in findings("MainActivity.kt", source)])
        owner = "package com.sennagiapp.mgaide\nval vm = MusicViewModel(app)"
        self.assertEqual([], findings("MGAideApplication.kt", owner))
        self.assertTrue(findings("MainActivity.kt", owner))

    def test_star_import_ignores_trivia_and_recognizes_indented_imports(self):
        source = '  import a.b.* // compatibility\nval example = """\nimport a.c.*\n"""'
        self.assertEqual(["a.b"], STAR_IMPORT.findall(visible_code(source)))
