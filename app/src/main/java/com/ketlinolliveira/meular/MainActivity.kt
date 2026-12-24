package com.ketlinolliveira.meular

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ketlinolliveira.meular.dados.ConvitePendente
import com.ketlinolliveira.meular.dominio.RegrasConvite
import com.ketlinolliveira.meular.ui.navegacao.Raiz
import com.ketlinolliveira.meular.ui.tema.MeuLarTema
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var convitePendente: ConvitePendente

    override fun onCreate(savedInstanceState: Bundle?) {
        // App só escuro: ícones claros nas barras do sistema, sempre.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        // A tela do sistema já é o primeiro quadro da abertura: sai na hora, sem a animação dela.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { it.remove() }
        }
        // Só na primeira criação: girar a tela recria a activity com o mesmo intent,
        // e o convite já respondido não pode voltar.
        if (savedInstanceState == null) lerConvite(intent)
        setContent {
            MeuLarTema {
                Raiz()
            }
        }
    }

    /** O app já estava aberto (singleTop) e chegou outro link. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        lerConvite(intent)
    }

    /** https://{host}/convite/{codigo}: guarda o código até a pessoa responder. */
    private fun lerConvite(intent: Intent?) {
        val link = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.data ?: return
        if (link.host != BuildConfig.HOST_PAGINA) return
        RegrasConvite.codigoDoTexto(link.path.orEmpty())?.let(convitePendente::guardar)
    }
}
