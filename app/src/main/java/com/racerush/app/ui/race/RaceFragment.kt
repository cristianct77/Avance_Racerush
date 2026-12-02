package com.racerush.app.ui.race

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.racerush.app.R
import com.racerush.app.databinding.FragmentRaceBinding
import com.racerush.app.domain.game.RaceEvent
import com.racerush.app.domain.game.RaceInput
import com.racerush.app.domain.game.RacePhase
import com.racerush.app.domain.game.RaceSnapshot
import com.racerush.app.domain.model.ControlMode
import com.racerush.app.domain.model.RaceMode
import com.racerush.app.domain.usecase.GameRules
import com.racerush.app.ui.common.appViewModels
import com.racerush.app.ui.common.collectWhileStarted
import com.racerush.app.ui.common.fadeOutLater
import com.racerush.app.ui.common.navigateSafe
import com.racerush.app.ui.common.popIn

/** Pantalla de juego: HUD, controles (botones o inclinación), nitro, pausa y eventos. */
class RaceFragment : Fragment() {

    private var _binding: FragmentRaceBinding? = null
    private val binding get() = _binding!!

    private val viewModel by appViewModels { c ->
        val args = requireArguments()
        RaceViewModel(
            trackId = args.getInt("trackId", 1),
            mode = runCatching { RaceMode.valueOf(args.getString("mode") ?: "") }.getOrDefault(RaceMode.QUICK),
            users = c.users, settings = c.settings, championships = c.championships, catalog = c.catalog,
            finishRace = c.finishRace, onSummary = { c.lastRaceSummary = it }
        )
    }

    private var tilt: TiltController? = null
    private var feedback: GameFeedback? = null
    private var controlMode = ControlMode.BUTTONS
    private var steerLeft = false
    private var steerRight = false
    private var nitroPressed = false

    // Últimos valores mostrados (para no redibujar textos si no cambian)
    private var shownCountdown = -1
    private var shownPosition = -1
    private var shownLap = -1
    private var shownSpeed = -1
    private var shownSecond = -1L

    private val backCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if (viewModel.paused.value) viewModel.resume() else viewModel.pause()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentRaceBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, backCallback)
        bindHold(binding.btnLeft) { steerLeft = it }
        bindHold(binding.btnRight) { steerRight = it }
        bindHold(binding.btnNitro) { nitroPressed = it }
        binding.btnPause.setOnClickListener { viewModel.pause() }
        binding.btnResume.setOnClickListener { viewModel.resume() }
        binding.btnRestart.setOnClickListener { resetHud(); viewModel.restart() }
        binding.btnExit.setOnClickListener { findNavController().navigateUp() }

        binding.raceView.onFrame = { dt -> onFrame(dt) }

        collectWhileStarted(viewModel.setup) { setup ->
            if (setup == null) return@collectWhileStarted
            binding.raceView.setup(setup.track, setup.geometry, setup.car.colorArgb)
            binding.tvTrack.text = setup.track.name
            controlMode = setup.settings.controlMode
            feedback?.release()
            feedback = GameFeedback(requireContext(), setup.settings.soundEnabled, setup.settings.vibrationEnabled)
            val useTilt = controlMode == ControlMode.TILT && (tilt?.isAvailable == true)
            binding.btnLeft.isVisible = !useTilt
            binding.btnRight.isVisible = !useTilt
            binding.tvTiltHint.isVisible = useTilt
            if (useTilt) tilt?.start()
        }
        collectWhileStarted(viewModel.paused) { paused ->
            binding.pauseOverlay.isVisible = paused
            if (paused) binding.pauseCard.popIn()
        }
        collectWhileStarted(viewModel.navigationEvents) { nav ->
            when (nav) {
                RaceNavigation.ShowResult -> navigateSafe(R.id.action_race_to_result)
                RaceNavigation.Exit -> findNavController().navigateUp()
            }
        }
    }

    private fun onFrame(dt: Float) {
        val b = _binding ?: return
        val steer = if (controlMode == ControlMode.TILT && tilt?.isAvailable == true) tilt?.steer ?: 0f
        else (if (steerRight) 1f else 0f) - (if (steerLeft) 1f else 0f)
        val s = viewModel.onFrame(dt, RaceInput(steer, nitroPressed)) ?: return
        b.raceView.render(s, dt)
        updateHud(s)
        feedback?.onEvents(s.events)
        showEventBanner(s)
    }

    private fun updateHud(s: RaceSnapshot) {
        val b = binding
        if (s.phase == RacePhase.COUNTDOWN && s.countdown != shownCountdown) {
            shownCountdown = s.countdown
            b.tvCountdown.isVisible = true
            b.tvCountdown.text = s.countdown.toString()
            b.tvCountdown.popIn()
        }
        if (RaceEvent.GO in s.events) {
            shownCountdown = 0
            b.tvCountdown.text = getString(R.string.countdown_go)
            b.tvCountdown.popIn { _binding?.tvCountdown?.fadeOutLater(400) }
        }
        if (s.position != shownPosition) {
            shownPosition = s.position
            b.tvPosition.text = s.position.toString()
            b.tvPositionTotal.text = getString(R.string.hud_total, s.totalRacers)
            b.tvPosition.setTextColor(if (s.position == 1) 0xFFFFC20E.toInt() else 0xFFFFFFFF.toInt())
        }
        if (s.lap != shownLap) {
            shownLap = s.lap
            b.tvLap.text = getString(R.string.hud_lap, s.lap, s.totalLaps)
        }
        val speed = s.speedKmh.toInt()
        if (speed != shownSpeed) {
            shownSpeed = speed
            b.tvSpeed.text = speed.toString()
        }
        val tenth = s.elapsedMs / 100
        if (tenth != shownSecond) {
            shownSecond = tenth
            b.tvTimer.text = GameRules.formatTime(s.elapsedMs)
            b.tvCoins.text = s.coins.toString()
        }
        b.progressRace.progress = (s.progress * 1000).toInt()
        b.nitroBar.progress = (s.nitroCharge * 100).toInt()
        b.btnNitro.alpha = if (s.nitroCharge > 0.02f) 1f else 0.4f
        b.btnNitro.scaleX = if (s.nitroActive) 1.12f else 1f
        b.btnNitro.scaleY = b.btnNitro.scaleX
    }

    private fun showEventBanner(s: RaceSnapshot) {
        val e = s.events
        val text = when {
            RaceEvent.CRASH in e -> getString(R.string.event_crash)
            RaceEvent.OIL in e -> getString(R.string.event_oil)
            RaceEvent.LAP in e -> if (s.lap == s.totalLaps) getString(R.string.event_last_lap) else getString(R.string.event_lap, s.lap)
            RaceEvent.OVERTAKE in e -> getString(R.string.event_overtake)
            RaceEvent.NITRO_PICKUP in e -> getString(R.string.event_nitro)
            RaceEvent.COIN in e -> getString(R.string.event_coin)
            else -> return
        }
        val banner = binding.tvEvent
        banner.text = text
        banner.isVisible = true
        banner.popIn { _binding?.tvEvent?.fadeOutLater(450) }
    }

    private fun resetHud() {
        shownCountdown = -1; shownPosition = -1; shownLap = -1; shownSpeed = -1; shownSecond = -1L
        binding.tvCountdown.alpha = 1f
    }

    /** Botón de mantener presionado (dirección y nitro). */
    @SuppressLint("ClickableViewAccessibility")
    private fun bindHold(view: View, onChange: (Boolean) -> Unit) {
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> { v.isPressed = true; onChange(true) }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    onChange(false)
                    if (event.actionMasked == MotionEvent.ACTION_UP) v.performClick()
                }
            }
            true
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tilt = TiltController(requireContext())
    }

    override fun onResume() {
        super.onResume()
        requireActivity().window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (controlMode == ControlMode.TILT) tilt?.start()
        binding.raceView.start()
    }

    override fun onPause() {
        super.onPause()
        requireActivity().window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        binding.raceView.stop()
        tilt?.stop()
        steerLeft = false; steerRight = false; nitroPressed = false
        // Al salir de la app durante la carrera, se pausa automáticamente.
        if (viewModel.currentSnapshot?.phase == RacePhase.RACING) viewModel.pause()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.raceView.onFrame = null
        feedback?.release()
        feedback = null
        _binding = null
    }
}
