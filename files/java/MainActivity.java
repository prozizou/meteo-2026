package com.meteo.atlas;
import android.Manifest;
import android.animation.*;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.*;
import android.net.*;
import android.os.*;
import android.text.*;
import android.text.style.*;
import android.util.*;
import android.view.*;
import android.view.View.*;
import android.view.animation.*;
import android.webkit.*;
import android.widget.*;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import java.io.*;
import java.text.*;
import java.util.*;
import java.util.regex.*;
import org.json.*;

public class MainActivity extends AppCompatActivity {
	
	private double latitude = 0;
	private double longitude = 0;
	private String nomVille = "";
	private double lieuActif = 0;
	private String villePerso = "";
	private volatile double requete = 0;
	private Runnable annulerLocalisation;
	private boolean logicInitialized;
	private final Handler freshnessHandler = new Handler(Looper.getMainLooper());
	private final Runnable freshnessCheck = new Runnable() {
		@Override public void run() {
			if (isDestroyed() || isFinishing()) return;
			_verifierFraicheur();
			freshnessHandler.postDelayed(this, 60000L);
		}
	};
	private boolean seizeJours = false;
	private boolean offlineSnapshot = false;
	private boolean saverSnapshot = false;
	private String displayedPayload = "";
	private boolean weatherHidden = false;
	private AtlasVoice atlasVoice;
	private AtlasAssistant atlasAssistant;
	
	private ScrollView vscroll_main;
	private LinearLayout linear_contenu;
	private LinearLayout linear_entete;
	private HorizontalScrollView hscroll_lieux;
	private LinearLayout linear_alertes;
	private TextView textview_statut;
	private ProgressBar progressbar_chargement;
	private LinearLayout linear_principal;
	private LinearLayout linear_details;
	private TextView textview_titre_air;
	private LinearLayout linear_air;
	private TextView textview_titre_heures;
	private HorizontalScrollView hscroll_heures;
	private TextView textview_titre_graphique;
	private LinearLayout linear_graphique;
	private TextView textview_titre_radar;
	private LinearLayout linear_radar;
	private TextView textview_titre_jours;
	private LinearLayout linear_jours;
	private TextView textview_titre_astro;
	private LinearLayout linear_astro;
	private TextView textview_source;
	private LinearLayout linear_titre;
	private TextView textview_alertes;
	private TextView textview_reglages;
	private TextView textview_actualiser;
	private TextView textview_ville;
	private TextView textview_date;
	private LinearLayout linear_lieux;
	private LinearLayout linear_icone;
	private TextView textview_temperature;
	private TextView textview_description;
	private TextView textview_minmax;
	private TextView textview_ressenti;
	private LinearLayout linear_ligne1;
	private LinearLayout linear_ligne2;
	private LinearLayout linear_ligne3;
	private TextView textview_humidite;
	private TextView textview_vent;
	private TextView textview_pression;
	private TextView textview_uv;
	private TextView textview_lever;
	private TextView textview_coucher;
	private LinearLayout linear_heures;
	
	@Override
	protected void onCreate(Bundle _savedInstanceState) {
		super.onCreate(_savedInstanceState);
		setContentView(R.layout.main);
		initialize(_savedInstanceState);
		
		if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_DENIED
		|| ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_DENIED) {
			ActivityCompat.requestPermissions(this, new String[] {Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 1000);
		} else {
			initializeLogic();
		}
	}
	
	@Override
	protected void onStart() {
		super.onStart();
		freshnessHandler.removeCallbacks(freshnessCheck);
		freshnessHandler.post(freshnessCheck);
	}

	@Override
	protected void onStop() {
		freshnessHandler.removeCallbacks(freshnessCheck);
		if (atlasVoice != null) atlasVoice.stop();
		super.onStop();
	}

	@Override
	protected void onDestroy() {
		requete++;
		_annulerLocalisation();
		freshnessHandler.removeCallbacksAndMessages(null);
		Finitions.arreter(textview_actualiser);
		if (linear_radar != null) _masquerRadarHorsConnexion();
		if (atlasVoice != null) atlasVoice.hide();
		if (atlasAssistant != null) atlasAssistant.hide();
		super.onDestroy();
	}

	@Override
	public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
		super.onRequestPermissionsResult(requestCode, permissions, grantResults);
		if (requestCode == 1000) {
			initializeLogic();
		}
	}
	
	private void initialize(Bundle _savedInstanceState) {
		vscroll_main = findViewById(R.id.vscroll_main);
		linear_contenu = findViewById(R.id.linear_contenu);
		linear_entete = findViewById(R.id.linear_entete);
		hscroll_lieux = findViewById(R.id.hscroll_lieux);
		linear_alertes = findViewById(R.id.linear_alertes);
		textview_statut = findViewById(R.id.textview_statut);
		progressbar_chargement = findViewById(R.id.progressbar_chargement);
		linear_principal = findViewById(R.id.linear_principal);
		linear_details = findViewById(R.id.linear_details);
		textview_titre_air = findViewById(R.id.textview_titre_air);
		linear_air = findViewById(R.id.linear_air);
		textview_titre_heures = findViewById(R.id.textview_titre_heures);
		hscroll_heures = findViewById(R.id.hscroll_heures);
		textview_titre_graphique = findViewById(R.id.textview_titre_graphique);
		linear_graphique = findViewById(R.id.linear_graphique);
		textview_titre_radar = findViewById(R.id.textview_titre_radar);
		linear_radar = findViewById(R.id.linear_radar);
		textview_titre_jours = findViewById(R.id.textview_titre_jours);
		linear_jours = findViewById(R.id.linear_jours);
		textview_titre_astro = findViewById(R.id.textview_titre_astro);
		linear_astro = findViewById(R.id.linear_astro);
		textview_source = findViewById(R.id.textview_source);
		linear_titre = findViewById(R.id.linear_titre);
		textview_alertes = findViewById(R.id.textview_alertes);
		textview_reglages = findViewById(R.id.textview_reglages);
		textview_actualiser = findViewById(R.id.textview_actualiser);
		textview_ville = findViewById(R.id.textview_ville);
		textview_date = findViewById(R.id.textview_date);
		linear_lieux = findViewById(R.id.linear_lieux);
		linear_icone = findViewById(R.id.linear_icone);
		textview_temperature = findViewById(R.id.textview_temperature);
		textview_description = findViewById(R.id.textview_description);
		textview_minmax = findViewById(R.id.textview_minmax);
		textview_ressenti = findViewById(R.id.textview_ressenti);
		linear_ligne1 = findViewById(R.id.linear_ligne1);
		linear_ligne2 = findViewById(R.id.linear_ligne2);
		linear_ligne3 = findViewById(R.id.linear_ligne3);
		textview_humidite = findViewById(R.id.textview_humidite);
		textview_vent = findViewById(R.id.textview_vent);
		textview_pression = findViewById(R.id.textview_pression);
		textview_uv = findViewById(R.id.textview_uv);
		textview_lever = findViewById(R.id.textview_lever);
		textview_coucher = findViewById(R.id.textview_coucher);
		linear_heures = findViewById(R.id.linear_heures);
	}
	
	private void initializeLogic() {
		if (logicInitialized || isDestroyed() || isFinishing()) return;
		logicInitialized = true;
		// ===== Météo Atlas : langue, thème, textes et cache =====
		Langue.init(this);
		final float dp = getResources().getDisplayMetrics().density;
		Theme.appliquer("sombre".equals(Reglages.theme(this)));
		vscroll_main.setFillViewport(true);
		hscroll_heures.setHorizontalScrollBarEnabled(false);
		hscroll_lieux.setHorizontalScrollBarEnabled(false);
		linear_heures.setPadding((int) (2 * dp), (int) (6 * dp), (int) (2 * dp), (int) (10 * dp));
		linear_lieux.setPadding((int) (2 * dp), (int) (4 * dp), (int) (2 * dp), (int) (8 * dp));
		lieuActif = -1;
		villePerso = "";
		
		// Textes dans la langue du téléphone (Resource Manager > values-xx > strings.xml)
		textview_ville.setText(Langue.t("ville_defaut"));
		textview_statut.setText("📍 " + Langue.t("statut_detection"));
		textview_description.setText(Langue.t("chargement"));
		textview_minmax.setText(Langue.t("max_min").replaceAll("%(\\d+\\$)?d", "--"));
		textview_ressenti.setText(Langue.t("ressenti").replaceAll("%(\\d+\\$)?d", "--"));
		textview_titre_heures.setText(Langue.t("titre_heures"));
		textview_titre_graphique.setText(Langue.t("titre_graphique"));
		textview_titre_jours.setText(Langue.t("titre_jours"));
		textview_titre_astro.setText(Langue.t("titre_astro"));
		textview_titre_air.setText(Langue.t("titre_air"));
		textview_titre_radar.setText(Langue.t("titre_radar"));
		textview_titre_radar.setVisibility(android.view.View.GONE);
		linear_radar.setVisibility(android.view.View.GONE);
		linear_alertes.setVisibility(android.view.View.GONE);
		textview_source.setText(Langue.t("source"));
		textview_humidite.setText(Langue.t("humidite") + "\n--");
		textview_vent.setText(Langue.f("vent", "") + "\n--");
		textview_pression.setText(Langue.t("pression") + "\n--");
		textview_uv.setText(Langue.t("uv") + "\n--");
		textview_lever.setText(Langue.t("lever_soleil") + "\n--");
		textview_coucher.setText(Langue.t("coucher_soleil") + "\n--");
		// Sens d'écriture : droite à gauche pour l'arabe, le persan, l'ourdou et l'hébreu
		getWindow().getDecorView().setLayoutDirection(Langue.rtl() ? android.view.View.LAYOUT_DIRECTION_RTL : android.view.View.LAYOUT_DIRECTION_LTR);
		
		_appliquerTheme();
		
		textview_alertes.setOnClickListener(new android.view.View.OnClickListener() {
			@Override
			public void onClick(android.view.View v) {
				Finitions.vibrer(v);
				_reglerAlertes();
			}
		});
		textview_reglages.setOnClickListener(new android.view.View.OnClickListener() {
			@Override
			public void onClick(android.view.View v) {
				Finitions.vibrer(v);
				_ouvrirReglages();
			}
		});
		// Relance la surveillance en arrière-plan (alertes et widget)
		if (Alertes.auMoinsUne(getApplicationContext()) || WidgetMeteo.present(getApplicationContext())) {
			Alertes.planifier(getApplicationContext());
		}
		textview_actualiser.setOnClickListener(new android.view.View.OnClickListener() {
			@Override
			public void onClick(android.view.View v) {
				Finitions.vibrer(v);
				_actualiser();
			}
		});
		
		// Tirer l'écran vers le bas pour actualiser (le bouton ↻ tourne pendant le geste)
		final float[] departTirer = {-1f};
		final boolean[] armeTirer = {false};
		vscroll_main.setOnTouchListener(new android.view.View.OnTouchListener() {
			@Override
			public boolean onTouch(android.view.View v, android.view.MotionEvent e) {
				switch (e.getActionMasked()) {
					case android.view.MotionEvent.ACTION_DOWN:
					departTirer[0] = vscroll_main.getScrollY() == 0 ? e.getRawY() : -1f;
					armeTirer[0] = false;
					break;
					case android.view.MotionEvent.ACTION_MOVE:
					if (departTirer[0] < 0) {
						if (vscroll_main.getScrollY() == 0) departTirer[0] = e.getRawY();
						break;
					}
					float d = e.getRawY() - departTirer[0];
					if (d > 0 && vscroll_main.getScrollY() == 0) {
						float t = Math.min(d * 0.45f, 120 * dp);
						linear_contenu.setTranslationY(t);
						textview_actualiser.setRotation(t * 3f);
						boolean arme = t > 70 * dp;
						if (arme && !armeTirer[0]) Finitions.vibrer(vscroll_main);
						armeTirer[0] = arme;
						return true;
					}
					break;
					case android.view.MotionEvent.ACTION_UP:
					case android.view.MotionEvent.ACTION_CANCEL:
					departTirer[0] = -1f;
					if (linear_contenu.getTranslationY() > 0) {
						linear_contenu.animate().translationY(0).setDuration(260).start();
						if (armeTirer[0]) {
							armeTirer[0] = false;
							_actualiser();
						} else {
							textview_actualiser.animate().rotation(0).setDuration(260).start();
						}
						return true;
					}
					break;
				}
				return false;
			}
		});
		
		// Afficher immédiatement la dernière météo connue (si elle existe)
		String cache = AtlasOffline.read(this, "", 0, 0);
		if (!cache.isEmpty()) {
			_afficherCacheHorsConnexion("", 0, 0);
		} else {
			// Premier lancement : blocs animés pendant le chargement
			Finitions.squelette(linear_heures, "heures");
			Finitions.squelette(linear_jours, "jours");
			Finitions.squelette(linear_graphique, "bloc");
			Finitions.squelette(linear_astro, "bloc");
		}
		Langue.convertir(vscroll_main);
		_demarrerLocalisation();
	}
	
	public void _demarrerLocalisation() {
		_demarrerLocalisation(false);
	}

	private void _annulerLocalisation() {
		Runnable cancellation = annulerLocalisation;
		annulerLocalisation = null;
		if (cancellation != null) cancellation.run();
	}

	private void _demarrerLocalisation(final boolean force) {
		if (isFinishing() || isDestroyed()) return;
		_annulerLocalisation();
		// ===== Détection de la position de l'utilisateur =====
		lieuActif = -1;
		villePerso = "";
		_afficherLieux();
		final double localisationRequete = ++requete;
		if (!force && _utiliserCacheEconomique("", 0, 0, false)) return;
		if (AtlasOffline.disconnected(this)) {
			_chargerMeteo(0, 0, false, force);
			return;
		}
		boolean cachePosition = _afficherCacheHorsConnexion("", 0, 0);
		if (!cachePosition) {
			_masquerDonneesMeteo();
			textview_ville.setText(Langue.t("ma_position"));
			textview_date.setText("");
			textview_statut.setText("📍 " + Langue.t("statut_detection"));
		}
		progressbar_chargement.setVisibility(android.view.View.VISIBLE);
		Finitions.tourner(textview_actualiser);
		final android.location.LocationManager lm = (android.location.LocationManager) getSystemService(android.content.Context.LOCATION_SERVICE);
		final boolean fine = androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED;
		final boolean coarse = androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED;
		if (lm == null || (!fine && !coarse)) {
			// Permission refusée : position approximative via l'adresse IP
			if (!cachePosition) textview_statut.setText("🌐 " + Langue.t("statut_refus"));
			_chargerMeteo(0, 0, false, force);
			return;
		}
		// 1) Dernière position connue, si elle est récente (moins de 20 min)
		android.location.Location meilleure = null;
		for (String fournisseur : lm.getProviders(true)) {
			try {
				android.location.Location l = lm.getLastKnownLocation(fournisseur);
				if (l != null && (meilleure == null || l.getTime() > meilleure.getTime())) {
					meilleure = l;
				}
			} catch (SecurityException e) {
			}
		}
		if (meilleure != null && System.currentTimeMillis() - meilleure.getTime() < 20L * 60L * 1000L) {
			_chargerMeteo(meilleure.getLatitude(), meilleure.getLongitude(), true, force);
			return;
		}
		// 2) Demande d'une position fraîche (réseau + GPS), avec délai maximum de 15 s
		final android.location.Location ancienne = meilleure;
		final boolean reseauActif = lm.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER);
		final boolean gpsActif = fine && lm.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER);
		if (!reseauActif && !gpsActif) {
			if (ancienne != null) {
				_chargerMeteo(ancienne.getLatitude(), ancienne.getLongitude(), true, force);
			} else {
				if (!cachePosition) textview_statut.setText("📡 " + Langue.t("statut_desactive"));
				_chargerMeteo(0, 0, false, force);
			}
			return;
		}
		final boolean[] termine = {false};
		final android.os.Handler minuteur = new android.os.Handler(android.os.Looper.getMainLooper());
		final android.location.LocationListener ecouteur = new android.location.LocationListener() {
			@Override
			public void onLocationChanged(android.location.Location position) {
				if (termine[0]) return;
				termine[0] = true;
				_annulerLocalisation();
				if (lieuActif >= 0 || localisationRequete != requete) return; // demande de localisation périmée
				_chargerMeteo(position.getLatitude(), position.getLongitude(), true, force);
			}
			
			@Override
			public void onStatusChanged(String fournisseur, int etat, android.os.Bundle extras) {
			}
			
			@Override
			public void onProviderEnabled(String fournisseur) {
			}
			
			@Override
			public void onProviderDisabled(String fournisseur) {
			}
		};
		annulerLocalisation = () -> {
			termine[0] = true;
			minuteur.removeCallbacksAndMessages(null);
			try { lm.removeUpdates(ecouteur); } catch (RuntimeException ignored) {}
		};
		try {
			if (reseauActif) {
				lm.requestLocationUpdates(android.location.LocationManager.NETWORK_PROVIDER, 0, 0, ecouteur, android.os.Looper.getMainLooper());
			}
			if (gpsActif) {
				lm.requestLocationUpdates(android.location.LocationManager.GPS_PROVIDER, 0, 0, ecouteur, android.os.Looper.getMainLooper());
			}
		} catch (RuntimeException e) {
			_annulerLocalisation();
			_chargerMeteo(0, 0, false, force);
			return;
		}
		minuteur.postDelayed(new Runnable() {
			@Override
			public void run() {
				if (termine[0]) return;
				_annulerLocalisation();
				if (lieuActif >= 0 || localisationRequete != requete) return;
				if (ancienne != null) {
					_chargerMeteo(ancienne.getLatitude(), ancienne.getLongitude(), true, force);
				} else {
					if (!cachePosition) textview_statut.setText("⏱️ " + Langue.t("statut_gps_lent"));
					_chargerMeteo(0, 0, false, force);
				}
			}
		}, 15000);
	}
	
	
	public void _chargerMeteo(final double _latitude, final double _longitude, final boolean _positionConnue) {
		_chargerMeteo(_latitude, _longitude, _positionConnue, false);
	}

	private void _chargerMeteo(final double _latitude, final double _longitude, final boolean _positionConnue, final boolean force) {
		if (isDestroyed() || isFinishing()) return;
		_annulerLocalisation();
		// ===== Téléchargement des données (ville + météo Open-Meteo) =====
		progressbar_chargement.setVisibility(android.view.View.VISIBLE);
		Finitions.tourner(textview_actualiser);
		if (_positionConnue) {
			textview_statut.setText("☁️ " + Langue.t("statut_chargement"));
		}
		final double latDepart = _latitude;
		final double lonDepart = _longitude;
		final boolean viaGps = _positionConnue;
		final String perso = villePerso; // nom d'un lieu enregistré (vide = ma position)
		requete = requete + 1;
		final double numeroRequete = requete;
		if (!force && _utiliserCacheEconomique(perso, latDepart, lonDepart, viaGps)) return;
		boolean saved = _afficherCacheHorsConnexion(perso, latDepart, lonDepart);
		if (!saved) {
			_masquerDonneesMeteo();
			textview_ville.setText(perso.isEmpty() ? Langue.t("ma_position") : perso);
			textview_date.setText("");
		}
		if (AtlasOffline.disconnected(this)) {
			progressbar_chargement.setVisibility(View.GONE);
			Finitions.arreter(textview_actualiser);
			if (!saved) textview_statut.setText(AtlasOffline.unavailable());
			return;
		}
		progressbar_chargement.setVisibility(View.VISIBLE);
		Finitions.tourner(textview_actualiser);
		if (!saved) textview_statut.setText("☁️ " + Langue.t("statut_chargement"));
		new Thread(new Runnable() {
			@Override
			public void run() {
				class Http {
					String get(String adresse) throws Exception {
						if (numeroRequete != requete) throw new java.io.InterruptedIOException("Superseded forecast request");
						java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(adresse).openConnection();
						c.setConnectTimeout(15000);
						c.setReadTimeout(20000);
						c.setRequestProperty("User-Agent", "MeteoAtlas/1.0 (Android)");
						c.setRequestProperty("Accept", "application/json");
						try {
							int code = c.getResponseCode();
							java.io.InputStream flux = code >= 400 ? c.getErrorStream() : c.getInputStream();
							if (flux == null) throw new Exception("HTTP " + code);
							java.io.BufferedReader lecteur = new java.io.BufferedReader(new java.io.InputStreamReader(flux, "UTF-8"));
							StringBuilder sb = new StringBuilder();
							String ligne;
							try {
								while ((ligne = lecteur.readLine()) != null) {
									if (numeroRequete != requete) throw new java.io.InterruptedIOException("Superseded forecast request");
									if (sb.length() + ligne.length() > 2000000) throw new java.io.IOException("Forecast response too large");
									sb.append(ligne);
								}
							} finally { lecteur.close(); }
							if (code >= 400) throw new Exception("HTTP " + code);
							return sb.toString();
						} finally {
							c.disconnect();
						}
					}
				}
				Http http = new Http();
				try {
					double lat = latDepart;
					double lon = lonDepart;
					String ville = "";
					String source = perso.isEmpty() ? "GPS" : "PERSO";
					if (!perso.isEmpty()) ville = perso;
					if (!viaGps) {
						// Position approximative à partir de l'adresse IP
						source = "IP";
						boolean trouve = false;
						try {
							org.json.JSONObject ip = new org.json.JSONObject(http.get("https://ipwho.is/?lang=" + Langue.codeIp()));
							if (ip.optBoolean("success", false)) {
								lat = ip.getDouble("latitude");
								lon = ip.getDouble("longitude");
								ville = ip.optString("city", "");
								trouve = true;
							}
						} catch (Exception e) {
						}
						if (!trouve) {
							org.json.JSONObject ip = new org.json.JSONObject(http.get("https://ipapi.co/json/"));
							if (!ip.has("latitude")) throw new Exception(Langue.t("erreur_ip"));
							lat = ip.getDouble("latitude");
							lon = ip.getDouble("longitude");
							ville = ip.optString("city", "");
						}
					}
					if ((viaGps && perso.isEmpty()) || ville.isEmpty()) {
						// Nom de la ville à partir des coordonnées
						try {
							org.json.JSONObject geo = new org.json.JSONObject(http.get(String.format(java.util.Locale.US,
							"https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=%.5f&longitude=%.5f&localityLanguage=%s", lat, lon, Langue.code())));
							String v = geo.optString("city", "");
							if (v.isEmpty()) v = geo.optString("locality", "");
							if (!v.isEmpty()) ville = v;
						} catch (Exception e) {
						}
					}
					if (ville.isEmpty()) ville = String.format(java.util.Locale.US, "%.3f, %.3f", lat, lon);
					String url = Alertes.urlMeteo(getApplicationContext(), lat, lon);
					org.json.JSONObject meteo = new org.json.JSONObject(http.get(url));
					if (!meteo.has("current")) throw new Exception(meteo.optString("reason", Langue.t("erreur_reponse")));
					org.json.JSONObject paquet = new org.json.JSONObject();
					paquet.put("ville", ville);
					paquet.put("latitude", lat);
					paquet.put("longitude", lon);
					paquet.put("source", source);
					paquet.put("maj", System.currentTimeMillis());
					paquet.put("meteo", meteo);
					// Qualité de l'air et poussière (Open-Meteo Air Quality, gratuit)
					try {
						paquet.put("air", new org.json.JSONObject(http.get(Alertes.urlAir(lat, lon))));
					} catch (Exception e) {
					}
					// Lever / coucher de la Lune et phase (MET Norway, gratuit, sans clé)
					try {
						int decalage = meteo.optInt("utc_offset_seconds", 0);
						int abs = Math.abs(decalage);
						String offset = String.format(java.util.Locale.US, "%s%02d:%02d", decalage >= 0 ? "%2B" : "-", abs / 3600, (abs % 3600) / 60);
						String date = meteo.getJSONObject("current").getString("time").substring(0, 10);
						org.json.JSONObject lune = new org.json.JSONObject(http.get(String.format(java.util.Locale.US,
						"https://api.met.no/weatherapi/sunrise/3.0/moon?lat=%.4f&lon=%.4f&date=%s&offset=%s", lat, lon, date, offset)));
						if (lune.optJSONObject("properties") != null) paquet.put("lune", lune.getJSONObject("properties"));
					} catch (Exception e) {
					}
					final String texte = paquet.toString();
					final double fLat = lat;
					final double fLon = lon;
					final String fVille = ville;
					runOnUiThread(new Runnable() {
						@Override
						public void run() {
							if (numeroRequete != requete || isDestroyed() || isFinishing()) return; // résultat périmé
							latitude = fLat;
							longitude = fLon;
							nomVille = fVille;
							android.content.SharedPreferences prefs = getSharedPreferences("meteo_atlas", android.content.Context.MODE_PRIVATE);
							prefs.edit().putString("derniere_meteo", texte).putString("widget_meteo", texte).apply();
							AtlasOffline.save(MainActivity.this, perso, latDepart, lonDepart, texte);
							offlineSnapshot = false;
							saverSnapshot = false;
							_afficherMeteo(texte);
							WidgetMeteo.dessiner(getApplicationContext());
							// Alertes en arrière-plan pour ce lieu (toutes les 30 min)
							Alertes.memoriserPosition(getApplicationContext(), fLat, fLon, fVille);
							if (WidgetMeteo.present(getApplicationContext())) Alertes.planifier(getApplicationContext());
							if (Alertes.auMoinsUne(getApplicationContext())) {
								Alertes.planifier(getApplicationContext());
								// Android 13+ : autorisation des notifications, demandée une seule fois
								if (android.os.Build.VERSION.SDK_INT >= 33 && !prefs.getBoolean("notif_demandee", false)
								&& checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
									prefs.edit().putBoolean("notif_demandee", true).apply();
									requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 2000);
								}
							}
						}
					});
				} catch (final Exception e) {
					runOnUiThread(new Runnable() {
						@Override
						public void run() {
							if (numeroRequete != requete || isDestroyed() || isFinishing()) return;
							progressbar_chargement.setVisibility(android.view.View.GONE);
							Finitions.arreter(textview_actualiser);
							if (!_afficherCacheHorsConnexion(perso, latDepart, lonDepart)) {
								_masquerDonneesMeteo();
								textview_statut.setText(AtlasOffline.unavailable());
							}
						}
					});
				}
			}
		}).start();
	}
	
	
	private boolean _utiliserCacheEconomique(String nom, double lat, double lon, boolean known) {
		String raw = AtlasDataSaver.reusable(this, nom, lat, lon, known);
		if (raw.isEmpty()) return false;
		offlineSnapshot = true;
		saverSnapshot = true;
		_afficherMeteo(raw);
		if (weatherHidden || !raw.equals(displayedPayload)) return false;
		try {
			JSONObject packet = new JSONObject(raw);
			double la = packet.getDouble("latitude"), lo = packet.getDouble("longitude");
			String city = packet.getString("ville");
			Alertes.memoriserPosition(getApplicationContext(), la, lo, city);
			getSharedPreferences("meteo_atlas", MODE_PRIVATE).edit().putString("widget_meteo", raw).apply();
			WidgetMeteo.dessiner(getApplicationContext());
			if (Alertes.auMoinsUne(this) || WidgetMeteo.present(this)) Alertes.planifier(this);
		} catch (Exception ignored) {}
		return true;
	}

	private boolean _afficherCacheHorsConnexion(String nom, double lat, double lon) {
		boolean wasSaver = saverSnapshot;
		saverSnapshot = false;
		String raw = AtlasOffline.read(this, nom, lat, lon);
		if (raw.isEmpty()) return false;
		if (!wasSaver && offlineSnapshot && raw.equals(displayedPayload) && !weatherHidden) {
			textview_statut.setText(Langue.chiffres(AtlasOffline.status(raw, nom.isEmpty())));
			return true;
		}
		offlineSnapshot = true;
		_afficherMeteo(raw);
		return !weatherHidden && raw.equals(displayedPayload);
	}

	private void _verifierFraicheur() {
		if (!logicInitialized || weatherHidden || displayedPayload.isEmpty()) return;
		try {
			JSONObject packet = new JSONObject(displayedPayload);
			long age = System.currentTimeMillis() - packet.optLong("maj", 0);
			if (age > 48L * 3600000L || age < -300000L) {
				_masquerDonneesMeteo();
				textview_date.setText("");
				textview_statut.setText(AtlasOffline.unavailable());
			} else if (!offlineSnapshot && (age > 30L * 60000L || AtlasOffline.disconnected(this))) {
				offlineSnapshot = true;
				saverSnapshot = false;
				_afficherMeteo(displayedPayload);
			} else if (saverSnapshot && AtlasOffline.disconnected(this)) {
				saverSnapshot = false;
				_afficherMeteo(displayedPayload);
			}
		} catch (Exception ignored) {}
	}

	private void _masquerDonneesMeteo() {
		if (atlasVoice != null) atlasVoice.hide();
		if (atlasAssistant != null) atlasAssistant.hide();
		displayedPayload = "";
		saverSnapshot = false;
		weatherHidden = true;
		View[] sections = {linear_principal, linear_details, textview_titre_air, linear_air,
			textview_titre_heures, hscroll_heures, textview_titre_graphique, linear_graphique,
			textview_titre_jours, linear_jours, textview_titre_astro, linear_astro, linear_alertes};
		for (View v : sections) v.setVisibility(View.GONE);
		View intelligence = linear_contenu.findViewWithTag("atlas_intelligence_card");
		if (intelligence != null) intelligence.setVisibility(View.GONE);
		_masquerRadarHorsConnexion();
	}

	private void _masquerRadarHorsConnexion() {
		textview_titre_radar.setVisibility(View.GONE);
		linear_radar.setVisibility(View.GONE);
		if (linear_radar.getChildCount() > 0 && linear_radar.getChildAt(0) instanceof WebView) {
			WebView radar = (WebView) linear_radar.getChildAt(0);
			linear_radar.removeAllViews();
			radar.stopLoading();
			radar.destroy();
		}
	}

	public void _afficherMeteo(final String _donnees) {
		// ===== Affichage des données météo =====
		try {
			final float dp = getResources().getDisplayMetrics().density;
			org.json.JSONObject paquet = new org.json.JSONObject(_donnees);
			org.json.JSONObject meteo = paquet.getJSONObject("meteo");
			org.json.JSONObject actuel = meteo.getJSONObject("current");
			org.json.JSONObject jours = meteo.getJSONObject("daily");
			org.json.JSONObject heures = meteo.getJSONObject("hourly");
			View[] sections = {linear_principal, linear_details, textview_titre_heures, hscroll_heures,
				textview_titre_graphique, linear_graphique, textview_titre_jours, linear_jours,
				textview_titre_astro, linear_astro};
			for (View v : sections) v.setVisibility(View.VISIBLE);
			weatherHidden = false;
			
			int code = actuel.optInt("weather_code", 0);
			boolean estJour = actuel.optInt("is_day", 1) == 1;
			long maj = paquet.optLong("maj", System.currentTimeMillis());
			
			// Thème clair le jour, sombre la nuit
			boolean modeNuit = Reglages.nuit(this, estJour);
			if (Theme.nuit != modeNuit) {
				Theme.appliquer(modeNuit);
				_appliquerTheme();
			}
			
			class Outils {
				String icone(int c, boolean jour) {
					if (c == 0) return jour ? "☀️" : "🌙";
					if (c == 1) return jour ? "🌤️" : "🌙";
					if (c == 2) return jour ? "⛅" : "☁️";
					if (c == 3) return "☁️";
					if (c == 45 || c == 48) return "🌫️";
					if (c >= 51 && c <= 57) return "🌦️";
					if (c == 61 || c == 80) return "🌦️";
					if ((c >= 63 && c <= 67) || c == 81 || c == 82) return "🌧️";
					if ((c >= 71 && c <= 77) || c == 85 || c == 86) return "🌨️";
					if (c >= 95) return "⛈️";
					return "🌡️";
				}
				
				CharSequence tuile(String titre, String valeur) {
					android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder();
					sb.append(titre);
					sb.setSpan(new android.text.style.ForegroundColorSpan(Theme.texte2), 0, sb.length(), 0);
					sb.append("\n");
					int debut = sb.length();
					sb.append(valeur);
					sb.setSpan(new android.text.style.RelativeSizeSpan(1.4f), debut, sb.length(), 0);
					sb.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), debut, sb.length(), 0);
					return sb;
				}
				
				String heure(String iso) {
					return iso.length() >= 16 ? iso.substring(11, 16) : iso;
				}
				
				String majuscule(String s) {
					return s.isEmpty() ? s : s.substring(0, 1).toUpperCase(Langue.locale()) + s.substring(1);
				}
				
				android.widget.TextView texteVue(CharSequence t, float taille, boolean gras, int couleur) {
					android.widget.TextView tv = new android.widget.TextView(MainActivity.this);
					tv.setText(t);
					tv.setTextColor(couleur);
					tv.setTextSize(taille);
					tv.setGravity(android.view.Gravity.CENTER);
					if (gras) tv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
					return tv;
				}
			}
			Outils w = new Outils();
			
			// --- En-tête ---
			textview_ville.setText("📍 " + paquet.optString("ville", Langue.t("ma_position")));
			try {
				java.text.SimpleDateFormat entree = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm", java.util.Locale.US);
				java.text.SimpleDateFormat sortie = new java.text.SimpleDateFormat("EEEE d MMMM · HH:mm", Langue.locale());
				textview_date.setText(w.majuscule(sortie.format(entree.parse(actuel.getString("time")))));
			} catch (Exception e) {
				textview_date.setText("");
			}
			
			// --- Fond animé selon le temps (poussière forte = brume de sable) ---
			org.json.JSONObject airFond = paquet.optJSONObject("air");
			boolean poussiereForte = airFond != null && airFond.optJSONObject("current") != null
			&& airFond.getJSONObject("current").optDouble("dust", 0) >= Alertes.SEUIL_POUSSIERE;
			if (vscroll_main.getBackground() instanceof FondAnime) {
				((FondAnime) vscroll_main.getBackground()).definir(code, estJour, Theme.nuit, poussiereForte);
			}
			
			// --- Grande carte (dégradé selon le temps) ---
			android.graphics.drawable.GradientDrawable principal = new android.graphics.drawable.GradientDrawable(
			android.graphics.drawable.GradientDrawable.Orientation.TL_BR, Theme.degrade(code, estJour));
			principal.setCornerRadius(28 * dp);
			linear_principal.setBackground(principal);
			org.json.JSONArray tMax = jours.getJSONArray("temperature_2m_max");
			org.json.JSONArray tMin = jours.getJSONArray("temperature_2m_min");
			// Grande icône animée
			linear_icone.removeAllViews();
			IconeMeteo grande = new IconeMeteo(this);
			grande.definir(code, estJour, false);
			grande.setLayoutParams(new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT));
			linear_icone.addView(grande);
			textview_temperature.setText(Math.round(actuel.optDouble("temperature_2m", 0)) + "°");
			textview_description.setText(Langue.meteo(code));
			textview_minmax.setText(Langue.f("max_min", Math.round(tMax.optDouble(0, 0)), Math.round(tMin.optDouble(0, 0))));
			textview_ressenti.setText(Langue.f("ressenti", Math.round(actuel.optDouble("apparent_temperature", 0))));
			
			// --- Détails ---
			String[] directions = Langue.directions();
			int dirIndex = (int) Math.round(actuel.optDouble("wind_direction_10m", 0) / 45.0) % 8;
			textview_humidite.setText(w.tuile(Langue.t("humidite"), actuel.optInt("relative_humidity_2m", 0) + " %"));
			textview_vent.setText(w.tuile(Langue.f("vent", directions[dirIndex]), Math.round(actuel.optDouble("wind_speed_10m", 0)) + " " + Reglages.uniteVent(this)));
			textview_pression.setText(w.tuile(Langue.t("pression"), Math.round(actuel.optDouble("pressure_msl", 0)) + " " + Langue.t("unite_pression")));
			textview_uv.setText(w.tuile(Langue.t("uv"), String.valueOf(Math.round(jours.getJSONArray("uv_index_max").optDouble(0, 0)))));
			textview_lever.setText(w.tuile(Langue.t("lever_soleil"), w.heure(jours.getJSONArray("sunrise").optString(0, ""))));
			textview_coucher.setText(w.tuile(Langue.t("coucher_soleil"), w.heure(jours.getJSONArray("sunset").optString(0, ""))));
			
			// --- Prévisions heure par heure (24 h) ---
			org.json.JSONArray hTemps = heures.getJSONArray("time");
			org.json.JSONArray hTemp = heures.getJSONArray("temperature_2m");
			org.json.JSONArray hCode = heures.getJSONArray("weather_code");
			org.json.JSONArray hPluie = heures.getJSONArray("precipitation_probability");
			org.json.JSONArray hJour = heures.getJSONArray("is_day");
			String heureActuelle = actuel.getString("time");
			if (heureActuelle.length() > 13) heureActuelle = heureActuelle.substring(0, 13);
			int depart = 0;
			for (int i = 0; i < hTemps.length(); i++) {
				if (hTemps.getString(i).startsWith(heureActuelle)) {
					depart = i;
					break;
				}
			}
			linear_heures.removeAllViews();
			for (int i = depart; i < Math.min(depart + 24, hTemps.length()); i++) {
				boolean courant = i == depart;
				int couleurTexte = courant ? Theme.BLANC : Theme.texte;
				android.widget.LinearLayout carte = new android.widget.LinearLayout(this);
				carte.setOrientation(android.widget.LinearLayout.VERTICAL);
				carte.setGravity(android.view.Gravity.CENTER);
				carte.setPadding((int) (10 * dp), (int) (14 * dp), (int) (10 * dp), (int) (14 * dp));
				if (courant) {
					carte.setBackground(Theme.arrondi(Theme.ACCENT, 22 * dp));
					carte.setElevation(Theme.nuit ? 0 : 5 * dp);
				} else {
					Theme.carte(carte, dp, 22);
					carte.setElevation(Theme.nuit ? 0 : 2 * dp);
				}
				android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams((int) (68 * dp), android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
				lp.setMargins((int) (4 * dp), 0, (int) (6 * dp), 0);
				carte.setLayoutParams(lp);
				android.widget.TextView tvHeure = w.texteVue(courant && !offlineSnapshot ? Langue.t("maintenant") : w.heure(hTemps.getString(i)), 12, courant, couleurTexte);
				tvHeure.setAlpha(courant ? 1f : 0.75f);
				carte.addView(tvHeure);
				IconeMeteo icH = new IconeMeteo(this);
				icH.definir(hCode.optInt(i, 0), hJour.optInt(i, 1) == 1, !courant && !Theme.nuit);
				android.widget.LinearLayout.LayoutParams lpIc = new android.widget.LinearLayout.LayoutParams((int) (40 * dp), (int) (40 * dp));
				lpIc.setMargins(0, (int) (6 * dp), 0, (int) (6 * dp));
				icH.setLayoutParams(lpIc);
				carte.addView(icH);
				carte.addView(w.texteVue(Math.round(hTemp.optDouble(i, 0)) + "°", 18, true, couleurTexte));
				int pluie = hPluie.optInt(i, 0);
				carte.addView(w.texteVue(pluie > 0 ? "💧" + pluie + "%" : " ", 11, false, courant ? 0xFFD6E2FF : Theme.ACCENT));
				linear_heures.addView(carte);
			}
			hscroll_heures.scrollTo(0, 0);
			
			// --- Prévisions jour par jour (7 ou 16 jours, toucher = détail) ---
			_afficherJours(_donnees);
			
			// --- Graphique + Soleil et Lune ---
			_dessinerGraphique(_donnees);
			_afficherAstro(_donnees);
			_afficherAir(_donnees);
			if (offlineSnapshot) {
				_masquerRadarHorsConnexion();
				linear_alertes.setVisibility(View.GONE);
				if (saverSnapshot && !AtlasOffline.disconnected(this)) _afficherRadarSurDemande(_donnees);
			} else {
				if (AtlasDataSaver.active(this)) _afficherRadarSurDemande(_donnees);
				else _afficherRadar(_donnees);
				_afficherAlertes(_donnees);
			}
			
			// --- Atlas Intelligence (local forecast summary) ---
			if (!offlineSnapshot) {
				AtlasIntelligence.render(this, linear_details, _donnees);
			} else {
				View intelligence = linear_contenu.findViewWithTag("atlas_intelligence_card");
				if (intelligence != null) intelligence.setVisibility(View.GONE);
			}

			// --- Atlas Voice: user-initiated local weather bulletin ---
			if (atlasVoice == null) atlasVoice = new AtlasVoice(this);
			atlasVoice.render(linear_details, _donnees, offlineSnapshot);
			// --- Atlas Assistant: local supported weather questions ---
			if (atlasAssistant == null) atlasAssistant = new AtlasAssistant(this);
			atlasAssistant.render(linear_details, _donnees, offlineSnapshot);

			// --- Statut ---
			progressbar_chargement.setVisibility(android.view.View.GONE);
			Finitions.arreter(textview_actualiser);
			String heureMaj = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(new java.util.Date(maj));
			String src = paquet.optString("source");
			String source = "IP".equals(src) ? Langue.t("source_ip") : ("PERSO".equals(src) ? Langue.t("source_perso") : Langue.t("source_gps"));
			textview_statut.setText(offlineSnapshot
				? (saverSnapshot && !AtlasOffline.disconnected(this) ? AtlasDataSaver.status(_donnees, !"PERSO".equals(src)) : AtlasOffline.status(_donnees, !"PERSO".equals(src)))
				: "✅ " + Langue.f("statut_maj", heureMaj, source)
				+ (AtlasDataSaver.active(this) ? AtlasDataSaver.tr(" · Économie de données", " · Data Saver") : ""));
			displayedPayload = _donnees;
			// Chiffres propres à la langue (arabe, persan, bengali…) sur tout l'écran
			Langue.convertir(vscroll_main);
		} catch (Exception e) {
			progressbar_chargement.setVisibility(android.view.View.GONE);
			_masquerDonneesMeteo();
			Finitions.arreter(textview_actualiser);
			textview_statut.setText("⚠️ " + Langue.f("erreur_donnees", e.getMessage()));
		}
	}
	
	
	public void _dessinerGraphique(final String _donnees) {
		// ===== Graphique météo animé et interactif (24 h) =====
		try {
			final float dp = getResources().getDisplayMetrics().density;
			org.json.JSONObject meteo = new org.json.JSONObject(_donnees).getJSONObject("meteo");
			org.json.JSONObject h = meteo.getJSONObject("hourly");
			String heureActuelle = meteo.getJSONObject("current").getString("time");
			if (heureActuelle.length() > 13) heureActuelle = heureActuelle.substring(0, 13);
			org.json.JSONArray temps = h.getJSONArray("time");
			int depart = 0;
			for (int i = 0; i < temps.length(); i++) {
				if (temps.getString(i).startsWith(heureActuelle)) {
					depart = i;
					break;
				}
			}
			final int n = Math.min(24, temps.length() - depart);
			if (n < 2) return;
			org.json.JSONArray jt = h.getJSONArray("temperature_2m");
			org.json.JSONArray jp = h.optJSONArray("precipitation_probability");
			org.json.JSONArray jv = h.optJSONArray("wind_speed_10m");
			final float[][] series = new float[3][n];
			final String[] heures = new String[n];
			for (int i = 0; i < n; i++) {
				series[0][i] = (float) jt.optDouble(depart + i, 0);
				series[1][i] = jp == null ? 0 : (float) jp.optDouble(depart + i, 0);
				series[2][i] = jv == null ? 0 : (float) jv.optDouble(depart + i, 0);
				String t = temps.getString(depart + i);
				heures[i] = Langue.libelleHeure(t.length() >= 13 ? t.substring(11, 13) : t);
			}
			
			class Graphique extends android.view.View {
				int mode = 0;
				int selection = -1;
				float progression = 0f;
				android.animation.ValueAnimator anim;
				final android.graphics.Paint pLigne = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
				final android.graphics.Paint pFond = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
				final android.graphics.Paint pTexte = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
				final android.graphics.Paint pPoint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
				final android.graphics.Paint pGrille = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
				
				Graphique(android.content.Context c) {
					super(c);
					pLigne.setStyle(android.graphics.Paint.Style.STROKE);
					pLigne.setStrokeWidth(3 * dp);
					pLigne.setStrokeCap(android.graphics.Paint.Cap.ROUND);
					pLigne.setStrokeJoin(android.graphics.Paint.Join.ROUND);
					pTexte.setColor(Theme.texte2);
					pTexte.setTextSize(11 * dp);
					pTexte.setTextAlign(android.graphics.Paint.Align.CENTER);
					pGrille.setColor(Theme.separateur);
					pGrille.setStrokeWidth(1 * dp);
					pGrille.setPathEffect(new android.graphics.DashPathEffect(new float[]{6 * dp, 6 * dp}, 0));
				}
				
				int couleur() {
					return mode == 0 ? Theme.ORANGE : (mode == 1 ? Theme.ACCENT : Theme.TURQUOISE);
				}
				
				String unite() {
					return mode == 0 ? "°" : (mode == 1 ? " %" : " " + Reglages.uniteVent(getContext()));
				}
				
				String resume() {
					float[] v = series[mode];
					int iMax = 0, iMin = 0;
					for (int i = 1; i < n; i++) {
						if (v[i] > v[iMax]) iMax = i;
						if (v[i] < v[iMin]) iMin = i;
					}
					if (mode == 0) {
						return Langue.f("resume_temp", Math.round(v[iMax]), heures[iMax], Math.round(v[iMin]), heures[iMin]);
					} else if (mode == 1) {
						return v[iMax] <= 0 ? Langue.t("resume_sans_pluie") : Langue.f("resume_pluie", Math.round(v[iMax]), heures[iMax]);
					}
					return Reglages.adapterVent(getContext(), Langue.f("resume_vent", Math.round(v[iMax]), heures[iMax], Math.round(v[iMin])));
				}
				
				void animer(int nouveauMode) {
					mode = nouveauMode;
					selection = -1;
					if (anim != null) anim.cancel();
					anim = android.animation.ValueAnimator.ofFloat(0f, 1f);
					anim.setDuration(1100);
					anim.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
					anim.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
						@Override
						public void onAnimationUpdate(android.animation.ValueAnimator a) {
							progression = ((Float) a.getAnimatedValue()).floatValue();
							invalidate();
						}
					});
					anim.start();
				}
				
				float gauche() {
					return 14 * dp;
				}
				
				float pas() {
					return (getWidth() - 28 * dp) / (n - 1);
				}
				
				@Override
				protected void onDraw(android.graphics.Canvas c) {
					super.onDraw(c);
					float[] v = series[mode];
					float g = gauche(), d = getWidth() - 14 * dp, haut = 30 * dp, bas = getHeight() - 26 * dp;
					float pas = pas();
					float min, max;
					if (mode == 1) {
						min = 0;
						max = 100;
					} else {
						min = v[0];
						max = v[0];
						for (float x : v) {
							min = Math.min(min, x);
							max = Math.max(max, x);
						}
						float marge = Math.max(1f, (max - min) * 0.18f);
						min -= marge;
						max += marge;
						if (mode == 2 && min < 0) min = 0;
					}
					// Grille
					for (int k = 0; k <= 3; k++) {
						float y = haut + (bas - haut) * k / 3f;
						c.drawLine(g, y, d, y, pGrille);
					}
					// Heures en bas
					pTexte.setColor(Theme.texte2);
					for (int i = 0; i < n; i += 3) {
						c.drawText(heures[i], g + pas * i, getHeight() - 8 * dp, pTexte);
					}
					int coul = couleur();
					float[] xs = new float[n];
					float[] ys = new float[n];
					for (int i = 0; i < n; i++) {
						xs[i] = g + pas * i;
						ys[i] = bas - (v[i] - min) / (max - min) * (bas - haut);
					}
					if (mode == 1) {
						// Barres (probabilité de pluie)
						pFond.setShader(null);
						float largeur = pas * 0.62f;
						for (int i = 0; i < n; i++) {
							float hauteur = (bas - ys[i]) * progression;
							pFond.setColor(i == selection ? Theme.JAUNE : coul);
							pFond.setAlpha(i == selection ? 255 : 220);
							if (hauteur > 0.5f) {
								c.drawRoundRect(new android.graphics.RectF(xs[i] - largeur / 2, bas - hauteur, xs[i] + largeur / 2, bas), 3 * dp, 3 * dp, pFond);
							}
							if (i % 3 == 0 && v[i] > 0 && selection < 0) {
								pTexte.setColor(Theme.texte);
								c.drawText(Langue.chiffres(Math.round(v[i] * progression) + "%"), xs[i], bas - hauteur - 6 * dp, pTexte);
							}
						}
					} else {
						// Courbe lissée + remplissage dégradé
						android.graphics.Path courbe = new android.graphics.Path();
						courbe.moveTo(xs[0], ys[0]);
						for (int i = 1; i < n; i++) {
							float mx = (xs[i - 1] + xs[i]) / 2;
							courbe.cubicTo(mx, ys[i - 1], mx, ys[i], xs[i], ys[i]);
						}
						android.graphics.Path zone = new android.graphics.Path(courbe);
						zone.lineTo(xs[n - 1], bas);
						zone.lineTo(xs[0], bas);
						zone.close();
						c.save();
						c.clipRect(0, 0, g + (d - g) * progression + 4 * dp, getHeight());
						pFond.setShader(new android.graphics.LinearGradient(0, haut, 0, bas, (coul & 0x00FFFFFF) | 0x55000000, coul & 0x00FFFFFF, android.graphics.Shader.TileMode.CLAMP));
						c.drawPath(zone, pFond);
						pLigne.setColor(coul);
						c.drawPath(courbe, pLigne);
						for (int i = 0; i < n; i += 3) {
							pPoint.setColor(coul);
							c.drawCircle(xs[i], ys[i], 4.5f * dp, pPoint);
							pPoint.setColor(Theme.carte);
							c.drawCircle(xs[i], ys[i], 2.5f * dp, pPoint);
							if (selection < 0) {
								pTexte.setColor(Theme.texte);
								c.drawText(Langue.chiffres(Math.round(v[i]) + (mode == 0 ? "°" : "")), xs[i], ys[i] - 9 * dp, pTexte);
							}
						}
						c.restore();
					}
					// Info-bulle au toucher
					if (selection >= 0 && selection < n) {
						float x = xs[selection];
						pGrille.setColor(Theme.texte2);
						c.drawLine(x, haut - 6 * dp, x, bas, pGrille);
						pGrille.setColor(Theme.separateur);
						if (mode != 1) {
							pPoint.setColor(coul);
							c.drawCircle(x, ys[selection], 7 * dp, pPoint);
							pPoint.setColor(Theme.carte);
							c.drawCircle(x, ys[selection], 3.5f * dp, pPoint);
						}
						String txt = heures[selection] + "  ·  " + Langue.chiffres(Math.round(v[selection]) + unite());
						pTexte.setColor(Theme.carte);
						pTexte.setFakeBoldText(true);
						float lt = pTexte.measureText(txt) + 20 * dp;
						float bx = Math.max(g, Math.min(x - lt / 2, d - lt));
						pPoint.setColor(Theme.texte);
						c.drawRoundRect(new android.graphics.RectF(bx, 2 * dp, bx + lt, 24 * dp), 12 * dp, 12 * dp, pPoint);
						c.drawText(txt, bx + lt / 2, 17 * dp, pTexte);
						pTexte.setFakeBoldText(false);
					}
				}
				
				@Override
				public boolean onTouchEvent(android.view.MotionEvent e) {
					int action = e.getActionMasked();
					if (action == android.view.MotionEvent.ACTION_DOWN || action == android.view.MotionEvent.ACTION_MOVE) {
						getParent().requestDisallowInterceptTouchEvent(true);
						int i = Math.round((e.getX() - gauche()) / pas());
						selection = Math.max(0, Math.min(n - 1, i));
						invalidate();
						return true;
					}
					if (action == android.view.MotionEvent.ACTION_UP || action == android.view.MotionEvent.ACTION_CANCEL) {
						getParent().requestDisallowInterceptTouchEvent(false);
						return true;
					}
					return super.onTouchEvent(e);
				}
			}
			
			linear_graphique.removeAllViews();
			// Onglets
			android.widget.LinearLayout onglets = new android.widget.LinearLayout(this);
			onglets.setOrientation(android.widget.LinearLayout.HORIZONTAL);
			final String[] noms = {"🌡️ " + Langue.t("onglet_temp"), "💧 " + Langue.t("onglet_pluie"), "💨 " + Langue.t("onglet_vent")};
			final android.widget.TextView[] puces = new android.widget.TextView[3];
			final android.widget.TextView resume = new android.widget.TextView(this);
			final Graphique graphique = new Graphique(this);
			for (int i = 0; i < 3; i++) {
				final int index = i;
				android.widget.TextView puce = new android.widget.TextView(this);
				puce.setText(noms[i]);
				puce.setTextSize(12);
				puce.setTextColor(Theme.texte);
				puce.setGravity(android.view.Gravity.CENTER);
				puce.setPadding((int) (8 * dp), (int) (8 * dp), (int) (8 * dp), (int) (8 * dp));
				android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
				lp.setMargins(i == 0 ? 0 : (int) (4 * dp), 0, i == 2 ? 0 : (int) (4 * dp), 0);
				puce.setLayoutParams(lp);
				puce.setOnClickListener(new android.view.View.OnClickListener() {
					@Override
					public void onClick(android.view.View vue) {
						Finitions.vibrer(vue);
						for (int k = 0; k < 3; k++) {
							android.graphics.drawable.GradientDrawable f = new android.graphics.drawable.GradientDrawable();
							f.setCornerRadius(20 * dp);
							f.setColor(k == index ? Theme.ACCENT : Theme.tuile);
							puces[k].setBackground(f);
							puces[k].setTextColor(k == index ? Theme.BLANC : Theme.texte);
							puces[k].setTypeface(k == index ? android.graphics.Typeface.DEFAULT_BOLD : android.graphics.Typeface.DEFAULT);
						}
						graphique.animer(index);
						resume.setText(graphique.resume());
					}
				});
				puces[i] = puce;
				onglets.addView(puce);
			}
			linear_graphique.addView(onglets);
			
			resume.setTextColor(Theme.texte2);
			resume.setTextSize(12);
			resume.setPadding(0, (int) (12 * dp), 0, (int) (4 * dp));
			linear_graphique.addView(resume);
			
			graphique.setLayoutParams(new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, (int) (210 * dp)));
			linear_graphique.addView(graphique);
			
			android.widget.TextView aide = new android.widget.TextView(this);
			aide.setText(Langue.t("aide_graphique"));
			aide.setTextColor(Theme.texte2);
			aide.setTextSize(11);
			aide.setGravity(android.view.Gravity.CENTER);
			linear_graphique.addView(aide);
			
			puces[0].performClick();
		} catch (Exception e) {
			linear_graphique.removeAllViews();
		}
	}
	
	
	public void _afficherAstro(final String _donnees) {
		// ===== Soleil et Lune (animations) =====
		try {
			final float dp = getResources().getDisplayMetrics().density;
			org.json.JSONObject paquet = new org.json.JSONObject(_donnees);
			org.json.JSONObject meteo = paquet.getJSONObject("meteo");
			org.json.JSONObject actuel = meteo.getJSONObject("current");
			org.json.JSONObject jours = meteo.getJSONObject("daily");
			final String lever = jours.getJSONArray("sunrise").optString(0, "");
			final String coucher = jours.getJSONArray("sunset").optString(0, "");
			String maintenant = actuel.optString("time", "");
			
			class Outils {
				int minutes(String iso) {
					try {
						return Integer.parseInt(iso.substring(11, 13)) * 60 + Integer.parseInt(iso.substring(14, 16));
					} catch (Exception e) {
						return -1;
					}
				}
				
				String heure(String iso) {
					return iso != null && iso.length() >= 16 ? iso.substring(11, 16) : "--:--";
				}
				
				String nomPhase(double p) {
					int i = (p < 0.03 || p >= 0.97) ? 0 : p < 0.22 ? 1 : p < 0.28 ? 2 : p < 0.47 ? 3 : p < 0.53 ? 4 : p < 0.72 ? 5 : p < 0.78 ? 6 : 7;
					return Langue.t("phase_" + i);
				}
			}
			final Outils o = new Outils();
			int mLever = o.minutes(lever);
			int mCoucher = o.minutes(coucher);
			int mMaintenant = o.minutes(maintenant);
			final boolean nuit = actuel.optInt("is_day", 1) == 0;
			float f = 0f;
			if (mLever >= 0 && mCoucher > mLever && mMaintenant >= 0) {
				f = (mMaintenant - mLever) / (float) (mCoucher - mLever);
			}
			final float fractionSoleil = Math.max(0f, Math.min(1f, f));
			
			// Phase de la Lune : met.no si disponible, sinon calcul astronomique local
			double cycle = 29.530588853;
			double age = (((offlineSnapshot ? paquet.optLong("maj", System.currentTimeMillis()) : System.currentTimeMillis()) - 947182440000L) / 86400000.0) % cycle;
			if (age < 0) age += cycle;
			double phaseCalc = age / cycle;
			org.json.JSONObject lune = paquet.optJSONObject("lune");
			String luneLever = "--:--", luneCoucher = "--:--";
			if (lune != null) {
				org.json.JSONObject mp = lune.optJSONObject("moonphase");
				if (mp == null) mp = lune.optJSONObject("phase");
				if (mp != null && mp.has("value")) phaseCalc = (mp.optDouble("value", phaseCalc * 360) / 360.0) % 1.0;
				org.json.JSONObject lr = lune.optJSONObject("moonrise");
				org.json.JSONObject lc = lune.optJSONObject("moonset");
				if (lr != null) luneLever = o.heure(lr.optString("time", ""));
				if (lc != null) luneCoucher = o.heure(lc.optString("time", ""));
			}
			final double phase = phaseCalc;
			final int illumination = (int) Math.round((1 - Math.cos(2 * Math.PI * phase)) / 2 * 100);
			
			// ---------- Vue 1 : course du soleil ----------
			class Ciel extends android.view.View {
				float anim = 0f;
				final long debut = android.os.SystemClock.uptimeMillis();
				final float[][] etoiles = new float[28][3];
				final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
				
				Ciel(android.content.Context c) {
					super(c);
					java.util.Random r = new java.util.Random(42);
					for (float[] e : etoiles) {
						e[0] = r.nextFloat();
						e[1] = r.nextFloat() * 0.8f;
						e[2] = r.nextFloat() * 6.28f;
					}
					android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0f, 1f);
					va.setDuration(2200);
					va.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
					va.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
						@Override
						public void onAnimationUpdate(android.animation.ValueAnimator a) {
							anim = ((Float) a.getAnimatedValue()).floatValue();
							invalidate();
						}
					});
					va.start();
				}
				
				@Override
				protected void onDraw(android.graphics.Canvas c) {
					super.onDraw(c);
					float t = (android.os.SystemClock.uptimeMillis() - debut) / 1000f;
					float w = getWidth(), h = getHeight();
					float base = h - 30 * dp;
					float cx = w / 2, rx = w / 2 - 28 * dp, ry = base - 18 * dp;
					android.graphics.RectF arc = new android.graphics.RectF(cx - rx, base - ry, cx + rx, base + ry);
					// Étoiles scintillantes la nuit
					if (nuit) {
						for (float[] e : etoiles) {
							float a = 0.25f + 0.75f * Math.abs((float) Math.sin(t * 1.3f + e[2]));
							p.setColor(Theme.texte);
							p.setAlpha((int) (a * 200 * anim));
							c.drawCircle(e[0] * w, e[1] * base, 1.4f * dp, p);
						}
					}
					// Horizon
					p.setStyle(android.graphics.Paint.Style.STROKE);
					p.setStrokeWidth(1.5f * dp);
					p.setPathEffect(null);
					p.setColor(Theme.separateur);
					c.drawLine(8 * dp, base, w - 8 * dp, base, p);
					// Trajectoire (pointillés)
					p.setPathEffect(new android.graphics.DashPathEffect(new float[]{5 * dp, 6 * dp}, 0));
					p.setColor(Theme.texte2);
					p.setAlpha(140);
					c.drawArc(arc, 180, 180, false, p);
					p.setPathEffect(null);
					float progression = nuit ? (fractionSoleil >= 1f ? 1f : 0f) : fractionSoleil;
					if (!nuit) {
						// Partie déjà parcourue
						p.setStrokeWidth(3 * dp);
						p.setColor(0xFFFFB300);
						c.drawArc(arc, 180, 180 * progression * anim, false, p);
						// Soleil avec halo pulsant
						double angle = Math.PI + Math.PI * progression * anim;
						float sx = (float) (cx + rx * Math.cos(angle));
						float sy = (float) (base + ry * Math.sin(angle));
						float halo = 22 * dp + 5 * dp * (float) Math.sin(t * 2.2f);
						p.setStyle(android.graphics.Paint.Style.FILL);
						p.setShader(new android.graphics.RadialGradient(sx, sy, halo, 0x99FFD54F, 0x00FFD54F, android.graphics.Shader.TileMode.CLAMP));
						c.drawCircle(sx, sy, halo, p);
						p.setShader(null);
						p.setColor(0xFFFFD54F);
						c.drawCircle(sx, sy, 10 * dp, p);
						p.setColor(0xFFFFF59D);
						c.drawCircle(sx, sy, 6 * dp, p);
					}
					// Textes
					p.setStyle(android.graphics.Paint.Style.FILL);
					p.setColor(Theme.texte);
					p.setTextSize(12 * dp);
					p.setTextAlign(android.graphics.Paint.Align.LEFT);
					c.drawText("🌅 " + Langue.chiffres(o.heure(lever)), 8 * dp, h - 8 * dp, p);
					p.setTextAlign(android.graphics.Paint.Align.RIGHT);
					c.drawText(Langue.chiffres(o.heure(coucher)) + " 🌇", w - 8 * dp, h - 8 * dp, p);
					p.setTextAlign(android.graphics.Paint.Align.CENTER);
					p.setColor(Theme.texte2);
					c.drawText(nuit ? Langue.t("soleil_couche") : Langue.f("course_soleil", Math.round(fractionSoleil * 100)), cx, h - 8 * dp, p);
					if (isShown()) postInvalidateDelayed(50);
				}
			}
			
			// ---------- Vue 2 : Lune avec sa phase ----------
			class Lune extends android.view.View {
				float anim = 0f;
				final long debut = android.os.SystemClock.uptimeMillis();
				final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
				
				Lune(android.content.Context c) {
					super(c);
					android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0f, 1f);
					va.setDuration(2400);
					va.setInterpolator(new android.view.animation.DecelerateInterpolator(1.4f));
					va.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
						@Override
						public void onAnimationUpdate(android.animation.ValueAnimator a) {
							anim = ((Float) a.getAnimatedValue()).floatValue();
							invalidate();
						}
					});
					va.start();
				}
				
				@Override
				protected void onDraw(android.graphics.Canvas c) {
					super.onDraw(c);
					float t = (android.os.SystemClock.uptimeMillis() - debut) / 1000f;
					float cx = getWidth() / 2f, cy = getHeight() / 2f;
					float r = Math.min(cx, cy) - 12 * dp;
					// Halo lumineux pulsant (proportionnel à l'illumination)
					float halo = r + 10 * dp + 3 * dp * (float) Math.sin(t * 1.6f);
					int alphaHalo = (int) (40 + 100 * illumination / 100f);
					p.setStyle(android.graphics.Paint.Style.FILL);
					p.setShader(new android.graphics.RadialGradient(cx, cy, halo, (alphaHalo << 24) | 0xFFF8E1, 0x00FFF8E1, android.graphics.Shader.TileMode.CLAMP));
					c.drawCircle(cx, cy, halo, p);
					p.setShader(null);
					// Face sombre
					p.setColor(0xFF3B4566);
					c.drawCircle(cx, cy, r, p);
					// Face éclairée (la phase se dessine progressivement)
					double ph = phase * anim;
					int clair = 0xFFFFEDB0;
					boolean croissante = ph <= 0.5;
					android.graphics.RectF disque = new android.graphics.RectF(cx - r, cy - r, cx + r, cy + r);
					p.setColor(clair);
					c.drawArc(disque, croissante ? -90 : 90, 180, true, p);
					float k = (float) Math.abs(Math.cos(2 * Math.PI * ph));
					boolean gibbeuse = (ph > 0.25 && ph < 0.75);
					p.setColor(gibbeuse ? clair : 0xFF3B4566);
					c.drawOval(new android.graphics.RectF(cx - r * k, cy - r, cx + r * k, cy + r), p);
					// Cratères discrets
					p.setColor(0x1A000000);
					c.drawCircle(cx - r * 0.3f, cy - r * 0.25f, r * 0.16f, p);
					c.drawCircle(cx + r * 0.25f, cy + r * 0.3f, r * 0.12f, p);
					c.drawCircle(cx + r * 0.1f, cy - r * 0.45f, r * 0.08f, p);
					if (isShown()) postInvalidateDelayed(50);
				}
			}
			
			linear_astro.removeAllViews();
			
			Ciel ciel = new Ciel(this);
			ciel.setLayoutParams(new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, (int) (150 * dp)));
			linear_astro.addView(ciel);
			
			android.widget.TextView duree = new android.widget.TextView(this);
			int mDuree = Math.max(0, mCoucher - mLever);
			duree.setText("☀️ " + Langue.f("duree_jour", mDuree / 60, mDuree % 60));
			duree.setTextColor(Theme.texte2);
			duree.setTextSize(13);
			duree.setGravity(android.view.Gravity.CENTER);
			duree.setPadding(0, (int) (10 * dp), 0, (int) (14 * dp));
			linear_astro.addView(duree);
			
			android.view.View separateur = new android.view.View(this);
			separateur.setBackgroundColor(Theme.separateur);
			separateur.setLayoutParams(new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, (int) Math.max(1, dp)));
			linear_astro.addView(separateur);
			
			android.widget.LinearLayout ligneLune = new android.widget.LinearLayout(this);
			ligneLune.setOrientation(android.widget.LinearLayout.HORIZONTAL);
			ligneLune.setGravity(android.view.Gravity.CENTER_VERTICAL);
			ligneLune.setPadding(0, (int) (14 * dp), 0, 0);
			Lune vueLune = new Lune(this);
			vueLune.setLayoutParams(new android.widget.LinearLayout.LayoutParams((int) (110 * dp), (int) (110 * dp)));
			ligneLune.addView(vueLune);
			
			android.widget.TextView infos = new android.widget.TextView(this);
			double joursAvantPleine = ((0.5 - phase + 1.0) % 1.0) * cycle;
			android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder();
			sb.append(o.nomPhase(phase));
			sb.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, sb.length(), 0);
			sb.setSpan(new android.text.style.RelativeSizeSpan(1.2f), 0, sb.length(), 0);
			sb.append("\n" + Langue.f("illumination", illumination));
			sb.append("\n" + Langue.f("age_lune", Math.round(phase * cycle)));
			sb.append("\n🌔 " + Langue.f("lever_coucher_lune", luneLever, luneCoucher));
			sb.append("\n" + (joursAvantPleine < 0.5 ? Langue.t("pleine_lune_bientot") : Langue.f("pleine_lune_dans", Math.round(joursAvantPleine))));
			infos.setText(sb);
			infos.setTextColor(Theme.texte);
			infos.setTextSize(13);
			infos.setLineSpacing(4 * dp, 1f);
			infos.setPadding((int) (14 * dp), 0, 0, 0);
			infos.setLayoutParams(new android.widget.LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			ligneLune.addView(infos);
			linear_astro.addView(ligneLune);
		} catch (Exception e) {
			linear_astro.removeAllViews();
		}
	}
	
	
	public void _afficherLieux() {
		// ===== Rangée des lieux : Ma position + lieux enregistrés + Ajouter =====
		try {
			final float dp = getResources().getDisplayMetrics().density;
			final android.content.SharedPreferences prefs = getSharedPreferences("meteo_atlas", android.content.Context.MODE_PRIVATE);
			final org.json.JSONArray lieux = new org.json.JSONArray(prefs.getString("lieux", "[]"));
			linear_lieux.removeAllViews();
			
			class Puce {
				android.widget.TextView creer(String texte, boolean actif) {
					android.widget.TextView tv = new android.widget.TextView(MainActivity.this);
					tv.setText(texte);
					tv.setTextSize(13);
					tv.setTextColor(actif ? Theme.BLANC : Theme.texte);
					tv.setSingleLine(true);
					tv.setTypeface(actif ? android.graphics.Typeface.DEFAULT_BOLD : android.graphics.Typeface.DEFAULT);
					tv.setPadding((int) (14 * dp), (int) (8 * dp), (int) (14 * dp), (int) (8 * dp));
					tv.setBackground(Theme.arrondi(actif ? Theme.ACCENT : Theme.carte, 20 * dp));
					tv.setElevation(Theme.nuit ? 0 : (actif ? 4 : 2) * dp);
					android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.WRAP_CONTENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
					lp.setMarginEnd((int) (8 * dp));
					lp.setMarginStart((int) (2 * dp));
					tv.setLayoutParams(lp);
					return tv;
				}
			}
			Puce puce = new Puce();
			
			// 1) Ma position (détection GPS / Internet)
			android.widget.TextView moi = puce.creer("📍 " + Langue.t("ma_position"), lieuActif < 0);
			moi.setOnClickListener(new android.view.View.OnClickListener() {
				@Override
				public void onClick(android.view.View v) {
					Finitions.vibrer(v);
					_demarrerLocalisation(true);
				}
			});
			linear_lieux.addView(moi);
			
			// 2) Lieux enregistrés
			for (int i = 0; i < lieux.length(); i++) {
				org.json.JSONObject l = lieux.getJSONObject(i);
				final int index = i;
				final String nom = l.optString("nom", "?");
				final double la = l.optDouble("lat", 0);
				final double lo = l.optDouble("lon", 0);
				android.widget.TextView tv = puce.creer("🏙️ " + nom, lieuActif == i);
				tv.setOnClickListener(new android.view.View.OnClickListener() {
					@Override
					public void onClick(android.view.View v) {
						Finitions.vibrer(v);
						lieuActif = index;
						villePerso = nom;
						_afficherLieux();
						_chargerMeteo(la, lo, true);
					}
				});
				tv.setOnLongClickListener(new android.view.View.OnLongClickListener() {
					@Override
					public boolean onLongClick(android.view.View v) {
						new android.app.AlertDialog.Builder(MainActivity.this)
						.setMessage(Langue.f("supprimer_lieu", nom))
						.setNegativeButton(Langue.t("annuler"), null)
						.setPositiveButton(Langue.t("supprimer"), new android.content.DialogInterface.OnClickListener() {
							@Override
							public void onClick(android.content.DialogInterface d, int w) {
								try {
									org.json.JSONArray liste = new org.json.JSONArray(prefs.getString("lieux", "[]"));
									org.json.JSONArray nouvelle = new org.json.JSONArray();
									for (int k = 0; k < liste.length(); k++) {
										if (k != index) nouvelle.put(liste.get(k));
									}
									prefs.edit().putString("lieux", nouvelle.toString()).apply();
									AtlasOffline.remove(MainActivity.this, nom, la, lo);
								} catch (Exception e) {
								}
								if (lieuActif == index) {
									_demarrerLocalisation();
								} else {
									if (lieuActif > index) lieuActif = lieuActif - 1;
									_afficherLieux();
								}
							}
						})
						.show();
						return true;
					}
				});
				linear_lieux.addView(tv);
			}
			
			// 3) Ajouter un lieu
			android.widget.TextView ajouter = puce.creer("＋ " + Langue.t("ajouter_lieu"), false);
			ajouter.setBackground(Theme.arrondi(Theme.JAUNE, 20 * dp));
			ajouter.setTextColor(Theme.ENCRE);
			ajouter.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
			ajouter.setOnClickListener(new android.view.View.OnClickListener() {
				@Override
				public void onClick(android.view.View v) {
					Finitions.vibrer(v);
					_ouvrirRecherche();
				}
			});
			linear_lieux.addView(ajouter);
		} catch (Exception e) {
		}
	}
	
	
	public void _ouvrirRecherche() {
		// ===== Boîte de recherche d'une ville (géocodage Open-Meteo) =====
		final float dp = getResources().getDisplayMetrics().density;
		final android.app.AlertDialog[] boite = new android.app.AlertDialog[1];
		
		android.widget.LinearLayout contenu = new android.widget.LinearLayout(this);
		contenu.setOrientation(android.widget.LinearLayout.VERTICAL);
		contenu.setPadding((int) (20 * dp), (int) (8 * dp), (int) (20 * dp), 0);
		
		final android.widget.EditText champ = new android.widget.EditText(this);
		champ.setHint(Langue.t("recherche_indice"));
		champ.setSingleLine(true);
		champ.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
		contenu.addView(champ);
		
		final android.widget.ProgressBar attente = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
		attente.setIndeterminate(true);
		attente.setVisibility(android.view.View.INVISIBLE);
		contenu.addView(attente);
		
		final android.widget.TextView info = new android.widget.TextView(this);
		info.setText(Langue.t("recherche_min"));
		info.setTextSize(13);
		info.setPadding(0, (int) (4 * dp), 0, (int) (4 * dp));
		contenu.addView(info);
		
		final android.widget.LinearLayout resultats = new android.widget.LinearLayout(this);
		resultats.setOrientation(android.widget.LinearLayout.VERTICAL);
		android.widget.ScrollView defilement = new android.widget.ScrollView(this);
		defilement.addView(resultats);
		defilement.setLayoutParams(new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, (int) (300 * dp)));
		contenu.addView(defilement);
		
		final android.os.Handler minuteur = new android.os.Handler(android.os.Looper.getMainLooper());
		final int[] numero = {0};
		final Runnable[] lancer = new Runnable[1];
		lancer[0] = new Runnable() {
			@Override
			public void run() {
				final String requeteTexte = champ.getText().toString().trim();
				if (requeteTexte.length() < 2) {
					resultats.removeAllViews();
					attente.setVisibility(android.view.View.INVISIBLE);
					info.setText(Langue.t("recherche_min"));
					return;
				}
				final int n = ++numero[0];
				attente.setVisibility(android.view.View.VISIBLE);
				new Thread(new Runnable() {
					@Override
					public void run() {
						try {
							String adresse = "https://geocoding-api.open-meteo.com/v1/search?name=" + java.net.URLEncoder.encode(requeteTexte, "UTF-8")
							+ "&count=10&format=json&language=" + Langue.code();
							java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(adresse).openConnection();
							c.setConnectTimeout(15000);
							c.setReadTimeout(15000);
							c.setRequestProperty("User-Agent", "MeteoAtlas/1.0 (Android)");
							java.io.BufferedReader lecteur = new java.io.BufferedReader(new java.io.InputStreamReader(c.getInputStream(), "UTF-8"));
							StringBuilder sb = new StringBuilder();
							String ligne;
							while ((ligne = lecteur.readLine()) != null) sb.append(ligne);
							lecteur.close();
							c.disconnect();
							final org.json.JSONArray res = new org.json.JSONObject(sb.toString()).optJSONArray("results");
							runOnUiThread(new Runnable() {
								@Override
								public void run() {
									if (n != numero[0]) return; // une recherche plus récente est en cours
									attente.setVisibility(android.view.View.INVISIBLE);
									resultats.removeAllViews();
									if (res == null || res.length() == 0) {
										info.setText(Langue.t("recherche_aucun"));
										return;
									}
									info.setText("");
									for (int i = 0; i < res.length(); i++) {
										org.json.JSONObject r = res.optJSONObject(i);
										if (r == null) continue;
										final String nom = r.optString("name", "");
										final double la = r.optDouble("latitude", 0);
										final double lo = r.optDouble("longitude", 0);
										final String pays = r.optString("country", "");
										String region = r.optString("admin1", "");
										String detail = region.isEmpty() || region.equals(nom) ? pays : region + ", " + pays;
										android.text.SpannableStringBuilder texte = new android.text.SpannableStringBuilder(nom);
										texte.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, nom.length(), 0);
										if (!detail.isEmpty()) {
											int debut = texte.length();
											texte.append("\n").append(detail);
											texte.setSpan(new android.text.style.RelativeSizeSpan(0.85f), debut, texte.length(), 0);
										}
										android.widget.TextView item = new android.widget.TextView(MainActivity.this);
										item.setText(texte);
										item.setTextSize(15);
										item.setPadding((int) (8 * dp), (int) (12 * dp), (int) (8 * dp), (int) (12 * dp));
										item.setBackgroundResource(android.R.drawable.list_selector_background);
										item.setOnClickListener(new android.view.View.OnClickListener() {
											@Override
											public void onClick(android.view.View v) {
												try {
													android.content.SharedPreferences prefs = getSharedPreferences("meteo_atlas", android.content.Context.MODE_PRIVATE);
													org.json.JSONArray lieux = new org.json.JSONArray(prefs.getString("lieux", "[]"));
													int trouve = -1;
													for (int k = 0; k < lieux.length(); k++) {
														org.json.JSONObject l = lieux.getJSONObject(k);
														if (Math.abs(l.optDouble("lat") - la) < 0.01 && Math.abs(l.optDouble("lon") - lo) < 0.01) {
															trouve = k;
															break;
														}
													}
													if (trouve < 0) {
														org.json.JSONObject nouveau = new org.json.JSONObject();
														nouveau.put("nom", nom);
														nouveau.put("pays", pays);
														nouveau.put("lat", la);
														nouveau.put("lon", lo);
														lieux.put(nouveau);
														prefs.edit().putString("lieux", lieux.toString()).apply();
														trouve = lieux.length() - 1;
														android.widget.Toast.makeText(MainActivity.this, Langue.t("astuce_supprimer"), android.widget.Toast.LENGTH_LONG).show();
													}
													lieuActif = trouve;
													villePerso = nom;
												} catch (Exception e) {
												}
												boite[0].dismiss();
												_afficherLieux();
												_chargerMeteo(la, lo, true);
											}
										});
										resultats.addView(item);
									}
								}
							});
						} catch (Exception e) {
							runOnUiThread(new Runnable() {
								@Override
								public void run() {
									if (n != numero[0]) return;
									attente.setVisibility(android.view.View.INVISIBLE);
									info.setText(Langue.t("recherche_erreur"));
								}
							});
						}
					}
				}).start();
			}
		};
		
		// Recherche automatique 0,45 s après la dernière lettre tapée
		champ.addTextChangedListener(new android.text.TextWatcher() {
			@Override
			public void beforeTextChanged(CharSequence s, int a, int b, int c) {
			}
			
			@Override
			public void onTextChanged(CharSequence s, int a, int b, int c) {
			}
			
			@Override
			public void afterTextChanged(android.text.Editable s) {
				minuteur.removeCallbacks(lancer[0]);
				minuteur.postDelayed(lancer[0], 450);
			}
		});
		champ.setOnEditorActionListener(new android.widget.TextView.OnEditorActionListener() {
			@Override
			public boolean onEditorAction(android.widget.TextView v, int action, android.view.KeyEvent e) {
				minuteur.removeCallbacks(lancer[0]);
				lancer[0].run();
				return true;
			}
		});
		
		boite[0] = new android.app.AlertDialog.Builder(this)
		.setTitle(Langue.t("ajouter_lieu"))
		.setView(contenu)
		.setNegativeButton(Langue.t("annuler"), null)
		.create();
		boite[0].getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
		boite[0].show();
		champ.requestFocus();
	}
	
	
	public void _actualiser() {
		// ===== Bouton ↻ : recharge le lieu affiché =====
		if (lieuActif >= 0) {
			try {
				org.json.JSONArray lieux = new org.json.JSONArray(getSharedPreferences("meteo_atlas", android.content.Context.MODE_PRIVATE).getString("lieux", "[]"));
				org.json.JSONObject l = lieux.getJSONObject((int) lieuActif);
				villePerso = l.optString("nom", "");
				_chargerMeteo(l.optDouble("lat", 0), l.optDouble("lon", 0), true, true);
				return;
			} catch (Exception e) {
			}
		}
		_demarrerLocalisation(true);
	}
	
	
	public void _appliquerTheme() {
		// ===== Couleurs des éléments fixes de l'écran (thème clair le jour, sombre la nuit) =====
		final float dp = getResources().getDisplayMetrics().density;
		Theme.barres(this);
		if (!(vscroll_main.getBackground() instanceof FondAnime)) vscroll_main.setBackground(new FondAnime());
		vscroll_main.getBackground().invalidateSelf();
		
		// En-tête et titres
		textview_ville.setTextColor(Theme.texte);
		textview_date.setTextColor(Theme.texte2);
		textview_statut.setTextColor(Theme.texte2);
		textview_source.setTextColor(Theme.texte2);
		android.widget.TextView[] titres = {textview_titre_heures, textview_titre_graphique, textview_titre_jours, textview_titre_astro, textview_titre_air, textview_titre_radar};
		for (android.widget.TextView t : titres) {
			t.setTextColor(Theme.texte);
		}
		textview_actualiser.setBackground(Theme.rond(Theme.ACCENT));
		textview_actualiser.setTextColor(Theme.BLANC);
		textview_actualiser.setElevation(Theme.nuit ? 0 : 4 * dp);
		textview_alertes.setBackground(Theme.rond(Theme.carte));
		textview_alertes.setElevation(Theme.nuit ? 0 : 3 * dp);
		textview_reglages.setBackground(Theme.rond(Theme.carte));
		textview_reglages.setElevation(Theme.nuit ? 0 : 3 * dp);
		progressbar_chargement.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(Theme.ACCENT));
		
		// Cartes blanches
		Theme.carte(linear_details, dp, 24);
		Theme.carte(linear_graphique, dp, 24);
		Theme.carte(linear_astro, dp, 24);
		Theme.carte(linear_air, dp, 24);
		Theme.carte(linear_radar, dp, 24);
		
		// Grande carte bleue (le dégradé change ensuite selon le temps)
		android.graphics.drawable.GradientDrawable principal = new android.graphics.drawable.GradientDrawable(
		android.graphics.drawable.GradientDrawable.Orientation.TL_BR, Theme.degrade(0, !Theme.nuit));
		principal.setCornerRadius(28 * dp);
		linear_principal.setBackground(principal);
		linear_principal.setElevation(Theme.nuit ? 0 : 8 * dp);
		android.widget.TextView[] blancs = {textview_temperature, textview_description, textview_minmax, textview_ressenti};
		for (android.widget.TextView t : blancs) {
			t.setTextColor(Theme.BLANC);
		}
		textview_minmax.setAlpha(0.92f);
		textview_ressenti.setAlpha(0.8f);
		
		// Tuiles de détails avec pastille ronde bleue
		android.widget.TextView[] tuiles = {textview_humidite, textview_vent, textview_pression, textview_uv, textview_lever, textview_coucher};
		String[] icones = {"💧", "💨", "🧭", "🔆", "🌅", "🌇"};
		for (int i = 0; i < tuiles.length; i++) {
			tuiles[i].setBackground(Theme.arrondi(Theme.tuile, 18 * dp));
			tuiles[i].setTextColor(Theme.texte);
			tuiles[i].setGravity(android.view.Gravity.CENTER_VERTICAL);
			tuiles[i].setCompoundDrawablePadding((int) (10 * dp));
			tuiles[i].setCompoundDrawablesRelative(Theme.pastille(this, icones[i], Theme.ACCENT, dp, 38), null, null, null);
		}
	}
	
	
	public void _afficherAlertes(final String _donnees) {
		// ===== Bandeau des alertes en cours (au-dessus de la grande carte) =====
		try {
			final float dp = getResources().getDisplayMetrics().density;
			java.util.ArrayList<Alertes.Alerte> liste = Alertes.calculer(this, new org.json.JSONObject(_donnees));
			linear_alertes.removeAllViews();
			linear_alertes.setVisibility(liste.isEmpty() ? android.view.View.GONE : android.view.View.VISIBLE);
			for (Alertes.Alerte a : liste) {
				android.widget.LinearLayout carte = new android.widget.LinearLayout(this);
				carte.setOrientation(android.widget.LinearLayout.HORIZONTAL);
				carte.setGravity(android.view.Gravity.CENTER_VERTICAL);
				carte.setPadding((int) (16 * dp), (int) (12 * dp), (int) (16 * dp), (int) (12 * dp));
				int[] couleurs = a.niveau >= 2 ? new int[]{0xFFEF5350, 0xFFC62828} : new int[]{0xFFFFB300, 0xFFF57C00};
				android.graphics.drawable.GradientDrawable fond = new android.graphics.drawable.GradientDrawable(
				android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT, couleurs);
				fond.setCornerRadius(20 * dp);
				carte.setBackground(fond);
				carte.setElevation(Theme.nuit ? 0 : 4 * dp);
				android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
				lp.setMargins((int) (2 * dp), 0, (int) (2 * dp), (int) (10 * dp));
				carte.setLayoutParams(lp);
				
				android.widget.TextView icone = new android.widget.TextView(this);
				icone.setText(Alertes.icone(a.type));
				icone.setTextSize(26);
				icone.setPadding(0, 0, (int) (12 * dp), 0);
				carte.addView(icone);
				
				android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(a.titre);
				sb.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, sb.length(), 0);
				sb.setSpan(new android.text.style.RelativeSizeSpan(1.1f), 0, sb.length(), 0);
				sb.append("\n").append(a.texte);
				android.widget.TextView texte = new android.widget.TextView(this);
				texte.setText(sb);
				texte.setTextColor(0xFFFFFFFF);
				texte.setTextSize(13);
				texte.setLineSpacing(2 * dp, 1f);
				texte.setLayoutParams(new android.widget.LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
				carte.addView(texte);
				
				// Petite pulsation pour attirer l'œil
				carte.setAlpha(0f);
				carte.setTranslationY(-12 * dp);
				carte.animate().alpha(1f).translationY(0).setDuration(450).start();
				linear_alertes.addView(carte);
			}
		} catch (Exception e) {
			linear_alertes.setVisibility(android.view.View.GONE);
		}
	}
	
	
	public void _reglerAlertes() {
		// ===== Réglage des alertes (bouton 🔔) =====
		final String[] types = Alertes.TYPES;
		final String[] libelles = new String[types.length];
		final boolean[] coches = new boolean[types.length];
		for (int i = 0; i < types.length; i++) {
			libelles[i] = Alertes.icone(types[i]) + "  " + Langue.t("alerte_type_" + types[i]);
			coches[i] = Alertes.actif(this, types[i]);
		}
		new android.app.AlertDialog.Builder(this)
		.setTitle("🔔 " + Langue.t("alertes_titre"))
		.setMultiChoiceItems(libelles, coches, new android.content.DialogInterface.OnMultiChoiceClickListener() {
			@Override
			public void onClick(android.content.DialogInterface d, int i, boolean coche) {
				coches[i] = coche;
			}
		})
		.setNeutralButton(Langue.t("alerte_test"), new android.content.DialogInterface.OnClickListener() {
			@Override
			public void onClick(android.content.DialogInterface d, int w) {
				if (android.os.Build.VERSION.SDK_INT >= 33
				&& checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
					requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 2000);
					return;
				}
				Alertes.notifier(getApplicationContext(), "Météo Atlas", "✅ " + Langue.t("alerte_test_texte"), 99);
			}
		})
		.setNegativeButton(Langue.t("annuler"), null)
		.setPositiveButton(android.R.string.ok, new android.content.DialogInterface.OnClickListener() {
			@Override
			public void onClick(android.content.DialogInterface d, int w) {
				for (int i = 0; i < types.length; i++) {
					Alertes.activer(getApplicationContext(), types[i], coches[i]);
				}
				if (Alertes.auMoinsUne(getApplicationContext())) {
					Alertes.planifier(getApplicationContext());
					if (android.os.Build.VERSION.SDK_INT >= 33
					&& checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
						requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 2000);
					}
				} else {
					Alertes.annuler(getApplicationContext());
				}
				_verifierFraicheur();
				if (!offlineSnapshot && !displayedPayload.isEmpty()) _afficherAlertes(displayedPayload);
			}
		})
		.show();
	}
	
	
	public void _afficherAir(final String _donnees) {
		// ===== Qualité de l'air et poussière (harmattan) =====
		try {
			final float dp = getResources().getDisplayMetrics().density;
			org.json.JSONObject paquet = new org.json.JSONObject(_donnees);
			org.json.JSONObject air = paquet.optJSONObject("air");
			if (air == null || air.optJSONObject("current") == null) {
				textview_titre_air.setVisibility(android.view.View.GONE);
				linear_air.setVisibility(android.view.View.GONE);
				return;
			}
			textview_titre_air.setVisibility(android.view.View.VISIBLE);
			linear_air.setVisibility(android.view.View.VISIBLE);
			org.json.JSONObject a = air.getJSONObject("current");
			final int aqi = a.optInt("us_aqi", 0);
			double pm25 = a.optDouble("pm2_5", 0);
			double pm10 = a.optDouble("pm10", 0);
			double poussiere = a.optDouble("dust", 0);
			
			// Catégories de l'indice US (EPA)
			final int[] bornes = {50, 100, 150, 200, 300};
			final int[] couleurs = {0xFF2ECC71, 0xFFF4C430, 0xFFFF8C00, 0xFFE53935, 0xFF8E44AD, 0xFF7B1F2E};
			int cat = 5;
			for (int i = 0; i < bornes.length; i++) {
				if (aqi <= bornes[i]) {
					cat = i;
					break;
				}
			}
			final int couleurCat = couleurs[cat];
			
			class Niveau {
				String poussiere(double v) {
					if (v < 50) return Langue.t("niveau_faible");
					if (v < 150) return Langue.t("niveau_modere");
					if (v < 400) return Langue.t("niveau_fort");
					return Langue.t("niveau_tres_fort");
				}
				
				int couleurPoussiere(double v) {
					if (v < 50) return 0xFF2ECC71;
					if (v < 150) return 0xFFF4C430;
					if (v < 400) return 0xFFFF8C00;
					return 0xFFE53935;
				}
			}
			Niveau n = new Niveau();
			
			// Jauge animée (dégradé vert -> bordeaux, curseur qui glisse jusqu'à la valeur)
			class Jauge extends android.view.View {
				float anim = 0f;
				final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
				
				Jauge(android.content.Context c) {
					super(c);
					android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0f, 1f);
					va.setDuration(1400);
					va.setInterpolator(new android.view.animation.DecelerateInterpolator(1.8f));
					va.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
						@Override
						public void onAnimationUpdate(android.animation.ValueAnimator v) {
							anim = ((Float) v.getAnimatedValue()).floatValue();
							invalidate();
						}
					});
					va.start();
				}
				
				@Override
				protected void onDraw(android.graphics.Canvas c) {
					super.onDraw(c);
					float w = getWidth(), h = getHeight();
					float r = 7 * dp, y = h / 2f;
					float g = r + 2 * dp, d = w - r - 2 * dp;
					p.setShader(new android.graphics.LinearGradient(g, 0, d, 0, couleurs, null, android.graphics.Shader.TileMode.CLAMP));
					c.drawRoundRect(new android.graphics.RectF(g, y - 4 * dp, d, y + 4 * dp), 4 * dp, 4 * dp, p);
					p.setShader(null);
					float x = g + (d - g) * Math.min(1f, aqi / 300f) * anim;
					if (Langue.rtl()) x = w - x;
					p.setColor(Theme.carte);
					c.drawCircle(x, y, r + 2 * dp, p);
					p.setColor(couleurCat);
					c.drawCircle(x, y, r, p);
				}
			}
			
			// Poussière des 24 prochaines heures (mini-barres)
			org.json.JSONObject hh = air.optJSONObject("hourly");
			final float[] barres = new float[24];
			int nb = 0;
			if (hh != null && hh.optJSONArray("dust") != null) {
				org.json.JSONArray t = hh.getJSONArray("time");
				org.json.JSONArray du = hh.getJSONArray("dust");
				String maintenant = a.optString("time", "");
				String h13 = maintenant.length() >= 13 ? maintenant.substring(0, 13) : maintenant;
				int dep = 0;
				for (int i = 0; i < t.length(); i++) {
					if (t.getString(i).startsWith(h13)) {
						dep = i;
						break;
					}
				}
				for (int i = 0; i < 24 && dep + i < du.length(); i++) {
					barres[i] = (float) du.optDouble(dep + i, 0);
					nb++;
				}
			}
			final int nbBarres = nb;
			final Niveau niv = n;
			
			class Barres extends android.view.View {
				float anim = 0f;
				final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
				
				Barres(android.content.Context c) {
					super(c);
					android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0f, 1f);
					va.setDuration(1100);
					va.setInterpolator(new android.view.animation.DecelerateInterpolator());
					va.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
						@Override
						public void onAnimationUpdate(android.animation.ValueAnimator v) {
							anim = ((Float) v.getAnimatedValue()).floatValue();
							invalidate();
						}
					});
					va.start();
				}
				
				@Override
				protected void onDraw(android.graphics.Canvas c) {
					super.onDraw(c);
					if (nbBarres == 0) return;
					float max = 150;
					for (int i = 0; i < nbBarres; i++) max = Math.max(max, barres[i]);
					float w = getWidth(), h = getHeight();
					float pas = w / nbBarres;
					for (int i = 0; i < nbBarres; i++) {
						float hauteur = Math.max(2 * dp, barres[i] / max * h * anim);
						float x = Langue.rtl() ? w - (i + 1) * pas : i * pas;
						p.setColor(niv.couleurPoussiere(barres[i]));
						c.drawRoundRect(new android.graphics.RectF(x + pas * 0.18f, h - hauteur, x + pas * 0.82f, h), 2 * dp, 2 * dp, p);
					}
				}
			}
			
			linear_air.removeAllViews();
			
			// Ligne 1 : grand indice + catégorie + conseil
			android.widget.LinearLayout entete = new android.widget.LinearLayout(this);
			entete.setOrientation(android.widget.LinearLayout.HORIZONTAL);
			entete.setGravity(android.view.Gravity.CENTER_VERTICAL);
			android.widget.TextView valeur = new android.widget.TextView(this);
			valeur.setText(String.valueOf(aqi));
			valeur.setTextSize(44);
			valeur.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
			valeur.setTextColor(couleurCat);
			valeur.setPadding(0, 0, (int) (14 * dp), 0);
			entete.addView(valeur);
			android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(Langue.t("aqi_" + cat));
			sb.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, sb.length(), 0);
			sb.setSpan(new android.text.style.ForegroundColorSpan(Theme.texte), 0, sb.length(), 0);
			sb.setSpan(new android.text.style.RelativeSizeSpan(1.15f), 0, sb.length(), 0);
			sb.append("\n").append(Langue.t("conseil_" + cat));
			android.widget.TextView cate = new android.widget.TextView(this);
			cate.setText(sb);
			cate.setTextSize(13);
			cate.setTextColor(Theme.texte2);
			cate.setLayoutParams(new android.widget.LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			entete.addView(cate);
			linear_air.addView(entete);
			
			Jauge jauge = new Jauge(this);
			android.widget.LinearLayout.LayoutParams lpJ = new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, (int) (26 * dp));
			lpJ.setMargins(0, (int) (10 * dp), 0, (int) (12 * dp));
			jauge.setLayoutParams(lpJ);
			linear_air.addView(jauge);
			
			// Ligne 2 : trois tuiles PM2.5 / PM10 / Poussière
			android.widget.LinearLayout tuiles = new android.widget.LinearLayout(this);
			tuiles.setOrientation(android.widget.LinearLayout.HORIZONTAL);
			String[] noms = {"PM2.5", "PM10", "🏜️ " + Langue.t("poussiere")};
			double[] valeurs = {pm25, pm10, poussiere};
			for (int i = 0; i < 3; i++) {
				android.text.SpannableStringBuilder t = new android.text.SpannableStringBuilder(noms[i]);
				t.setSpan(new android.text.style.ForegroundColorSpan(Theme.texte2), 0, t.length(), 0);
				t.append("\n");
				int deb = t.length();
				t.append(String.valueOf(Math.round(valeurs[i])));
				t.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), deb, t.length(), 0);
				t.setSpan(new android.text.style.RelativeSizeSpan(1.35f), deb, t.length(), 0);
				t.append(" µg/m³");
				if (i == 2) {
					t.append("\n");
					int d2 = t.length();
					t.append(n.poussiere(poussiere));
					t.setSpan(new android.text.style.ForegroundColorSpan(n.couleurPoussiere(poussiere)), d2, t.length(), 0);
					t.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), d2, t.length(), 0);
				}
				android.widget.TextView tv = new android.widget.TextView(this);
				tv.setText(t);
				tv.setTextSize(12);
				tv.setTextColor(Theme.texte);
				tv.setPadding((int) (12 * dp), (int) (10 * dp), (int) (12 * dp), (int) (10 * dp));
				tv.setBackground(Theme.arrondi(Theme.tuile, 16 * dp));
				android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.MATCH_PARENT, i == 2 ? 1.3f : 1f);
				lp.setMargins(i == 0 ? 0 : (int) (4 * dp), 0, i == 2 ? 0 : (int) (4 * dp), 0);
				tv.setLayoutParams(lp);
				tuiles.addView(tv);
			}
			linear_air.addView(tuiles);
			
			// Ligne 3 : poussière sur 24 h
			if (nbBarres > 0) {
				android.widget.TextView titreBarres = new android.widget.TextView(this);
				titreBarres.setText(Langue.t("poussiere_24h"));
				titreBarres.setTextSize(12);
				titreBarres.setTextColor(Theme.texte2);
				titreBarres.setPadding(0, (int) (14 * dp), 0, (int) (6 * dp));
				linear_air.addView(titreBarres);
				Barres b = new Barres(this);
				b.setLayoutParams(new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, (int) (44 * dp)));
				linear_air.addView(b);
			}
		} catch (Exception e) {
			textview_titre_air.setVisibility(android.view.View.GONE);
			linear_air.setVisibility(android.view.View.GONE);
		}
	}
	
	
	public void _afficherJours(final String _donnees) {
		// ===== Prévisions jour par jour (7 ou 16 jours) — toucher une ligne ouvre le détail =====
		try {
			final float dp = getResources().getDisplayMetrics().density;
			final String donnees = _donnees;
			org.json.JSONObject jours = new org.json.JSONObject(_donnees).getJSONObject("meteo").getJSONObject("daily");
			org.json.JSONArray dDates = jours.getJSONArray("time");
			org.json.JSONArray dCode = jours.getJSONArray("weather_code");
			org.json.JSONArray dPluie = jours.getJSONArray("precipitation_probability_max");
			org.json.JSONArray tMax = jours.getJSONArray("temperature_2m_max");
			org.json.JSONArray tMin = jours.getJSONArray("temperature_2m_min");
			java.text.SimpleDateFormat lectureJour = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
			java.text.SimpleDateFormat nomJour = new java.text.SimpleDateFormat("EEEE d", Langue.locale());
			int total = Math.min(seizeJours ? 16 : 7, dDates.length());
			textview_titre_jours.setText(Langue.chiffres(seizeJours && dDates.length() > 7 ? Langue.t("titre_jours_16") : Langue.t("titre_jours")));
			linear_jours.removeAllViews();
			for (int i = 0; i < total; i++) {
				final int index = i;
				boolean aujourdhui = i == 0;
				int cTexte = aujourdhui ? Theme.BLANC : Theme.texte;
				int cTexte2 = aujourdhui ? 0xCCFFFFFF : Theme.texte2;
				android.widget.LinearLayout ligne = new android.widget.LinearLayout(this);
				ligne.setOrientation(android.widget.LinearLayout.HORIZONTAL);
				ligne.setGravity(android.view.Gravity.CENTER_VERTICAL);
				ligne.setPadding((int) (18 * dp), (int) (14 * dp), (int) (12 * dp), (int) (14 * dp));
				if (aujourdhui) {
					ligne.setBackground(Theme.arrondi(Theme.ACCENT, 20 * dp));
					ligne.setElevation(Theme.nuit ? 0 : 5 * dp);
				} else {
					Theme.carte(ligne, dp, 20);
					ligne.setElevation(Theme.nuit ? 0 : 2 * dp);
				}
				android.widget.LinearLayout.LayoutParams lpLigne = new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
				lpLigne.setMargins((int) (2 * dp), 0, (int) (2 * dp), (int) (10 * dp));
				ligne.setLayoutParams(lpLigne);
				
				String libelle;
				if (i == 0 && !offlineSnapshot) {
					libelle = Langue.t("aujourdhui");
				} else if (i == 1 && !offlineSnapshot) {
					libelle = Langue.t("demain");
				} else {
					try {
						String brut = nomJour.format(lectureJour.parse(dDates.getString(i)));
						libelle = brut.isEmpty() ? brut : brut.substring(0, 1).toUpperCase(Langue.locale()) + brut.substring(1);
					} catch (Exception e) {
						libelle = dDates.getString(i);
					}
				}
				android.widget.TextView tvJour = new android.widget.TextView(this);
				tvJour.setText(libelle);
				tvJour.setTextSize(15);
				tvJour.setTextColor(cTexte);
				if (aujourdhui) tvJour.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
				tvJour.setLayoutParams(new android.widget.LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
				ligne.addView(tvJour);
				
				IconeMeteo icJ = new IconeMeteo(this);
				icJ.definir(dCode.optInt(i, 0), true, !aujourdhui && !Theme.nuit);
				icJ.setLayoutParams(new android.widget.LinearLayout.LayoutParams((int) (40 * dp), (int) (34 * dp)));
				ligne.addView(icJ);
				
				int pluieJour = dPluie.optInt(i, 0);
				android.widget.TextView tvPluie = new android.widget.TextView(this);
				tvPluie.setText(pluieJour > 0 ? "💧" + pluieJour + "%" : "");
				tvPluie.setTextSize(12);
				tvPluie.setGravity(android.view.Gravity.CENTER);
				tvPluie.setTextColor(aujourdhui ? 0xFFD6E2FF : Theme.ACCENT);
				tvPluie.setLayoutParams(new android.widget.LinearLayout.LayoutParams((int) (54 * dp), android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
				ligne.addView(tvPluie);
				
				String max = Math.round(tMax.optDouble(i, 0)) + "°";
				String min = Math.round(tMin.optDouble(i, 0)) + "°";
				android.text.SpannableStringBuilder temp = new android.text.SpannableStringBuilder(max);
				temp.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, max.length(), 0);
				temp.setSpan(new android.text.style.RelativeSizeSpan(1.15f), 0, max.length(), 0);
				int debutMin = temp.length();
				temp.append("  ").append(min);
				temp.setSpan(new android.text.style.ForegroundColorSpan(cTexte2), debutMin, temp.length(), 0);
				android.widget.TextView tvTemp = new android.widget.TextView(this);
				tvTemp.setText(temp);
				tvTemp.setTextSize(15);
				tvTemp.setTextColor(cTexte);
				tvTemp.setGravity(android.view.Gravity.END | android.view.Gravity.CENTER_VERTICAL);
				tvTemp.setLayoutParams(new android.widget.LinearLayout.LayoutParams((int) (78 * dp), android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
				ligne.addView(tvTemp);
				
				android.widget.TextView fleche = new android.widget.TextView(this);
				fleche.setText(Langue.rtl() ? "‹" : "›");
				fleche.setTextSize(20);
				fleche.setTextColor(cTexte2);
				fleche.setPadding((int) (8 * dp), 0, 0, 0);
				ligne.addView(fleche);
				
				ligne.setClickable(true);
				ligne.setOnClickListener(new android.view.View.OnClickListener() {
					@Override
					public void onClick(android.view.View v) {
						v.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
						_ouvrirJour(index, donnees);
					}
				});
				linear_jours.addView(ligne);
			}
			
			// Bouton « Voir 16 jours » / « Réduire »
			if (dDates.length() > 7) {
				android.widget.TextView bascule = new android.widget.TextView(this);
				bascule.setText(seizeJours ? Langue.t("reduire") + "  ▴" : Langue.t("voir_16_jours") + "  ▾");
				bascule.setTextSize(14);
				bascule.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
				bascule.setTextColor(Theme.ACCENT);
				bascule.setGravity(android.view.Gravity.CENTER);
				bascule.setPadding(0, (int) (10 * dp), 0, (int) (10 * dp));
				bascule.setOnClickListener(new android.view.View.OnClickListener() {
					@Override
					public void onClick(android.view.View v) {
						seizeJours = !seizeJours;
						_afficherJours(donnees);
					}
				});
				linear_jours.addView(bascule);
			}
			Langue.convertir(linear_jours);
		} catch (Exception e) {
		}
	}
	
	
	public void _ouvrirJour(final double _index, final String _donnees) {
		// ===== Détail d'un jour (panneau qui monte du bas de l'écran) =====
		try {
			final float dp = getResources().getDisplayMetrics().density;
			final int i = (int) _index;
			org.json.JSONObject meteo = new org.json.JSONObject(_donnees).getJSONObject("meteo");
			org.json.JSONObject jours = meteo.getJSONObject("daily");
			org.json.JSONObject heures = meteo.getJSONObject("hourly");
			String date = jours.getJSONArray("time").getString(i);
			int code = jours.getJSONArray("weather_code").optInt(i, 0);
			
			class Outils {
				String heure(String iso) {
					return iso != null && iso.length() >= 16 ? iso.substring(11, 16) : "--:--";
				}
				
				double val(org.json.JSONObject o, String cle, int idx) {
					org.json.JSONArray a = o.optJSONArray(cle);
					return a == null ? Double.NaN : a.optDouble(idx, Double.NaN);
				}
				
				String nombre(double v, String suffixe) {
					return Double.isNaN(v) ? "--" : Math.round(v) + suffixe;
				}
				
				android.widget.TextView texte(CharSequence t, float taille, int couleur, boolean gras) {
					android.widget.TextView tv = new android.widget.TextView(MainActivity.this);
					tv.setText(t);
					tv.setTextSize(taille);
					tv.setTextColor(couleur);
					if (gras) tv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
					return tv;
				}
				
				android.widget.TextView tuile(String titre, String valeur) {
					android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(titre);
					sb.setSpan(new android.text.style.ForegroundColorSpan(Theme.texte2), 0, sb.length(), 0);
					sb.append("\n");
					int d = sb.length();
					sb.append(valeur);
					sb.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), d, sb.length(), 0);
					sb.setSpan(new android.text.style.RelativeSizeSpan(1.3f), d, sb.length(), 0);
					android.widget.TextView tv = texte(sb, 12, Theme.texte, false);
					tv.setPadding((int) (14 * dp), (int) (10 * dp), (int) (14 * dp), (int) (10 * dp));
					tv.setBackground(Theme.arrondi(Theme.tuile, 16 * dp));
					return tv;
				}
			}
			Outils o = new Outils();
			
			final android.app.Dialog boite = new android.app.Dialog(this);
			boite.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
			android.widget.ScrollView defil = new android.widget.ScrollView(this);
			android.widget.LinearLayout contenu = new android.widget.LinearLayout(this);
			contenu.setOrientation(android.widget.LinearLayout.VERTICAL);
			contenu.setPadding((int) (22 * dp), (int) (10 * dp), (int) (22 * dp), (int) (22 * dp));
			android.graphics.drawable.GradientDrawable fond = new android.graphics.drawable.GradientDrawable();
			fond.setColor(Theme.fond);
			float r = 28 * dp;
			fond.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
			defil.setBackground(fond);
			defil.addView(contenu);
			
			// Poignée
			android.view.View poignee = new android.view.View(this);
			poignee.setBackground(Theme.arrondi(Theme.texte2, 3 * dp));
			poignee.setAlpha(0.4f);
			android.widget.LinearLayout.LayoutParams lpP = new android.widget.LinearLayout.LayoutParams((int) (42 * dp), (int) (5 * dp));
			lpP.gravity = android.view.Gravity.CENTER_HORIZONTAL;
			lpP.setMargins(0, 0, 0, (int) (14 * dp));
			poignee.setLayoutParams(lpP);
			contenu.addView(poignee);
			
			// Titre : jour complet
			String titre = date;
			try {
				String brut = new java.text.SimpleDateFormat("EEEE d MMMM", Langue.locale())
				.format(new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).parse(date));
				titre = brut.substring(0, 1).toUpperCase(Langue.locale()) + brut.substring(1);
			} catch (Exception e) {
			}
			if (i == 0) titre = Langue.t("aujourdhui") + " · " + titre;
			if (i == 1) titre = Langue.t("demain") + " · " + titre;
			contenu.addView(o.texte(titre, 20, Theme.texte, true));
			
			// En-tête : icône animée + description + max/min
			android.widget.LinearLayout entete = new android.widget.LinearLayout(this);
			entete.setOrientation(android.widget.LinearLayout.HORIZONTAL);
			entete.setGravity(android.view.Gravity.CENTER_VERTICAL);
			entete.setPadding(0, (int) (12 * dp), 0, (int) (14 * dp));
			IconeMeteo icone = new IconeMeteo(this);
			icone.definir(code, true, !Theme.nuit);
			icone.setLayoutParams(new android.widget.LinearLayout.LayoutParams((int) (88 * dp), (int) (88 * dp)));
			entete.addView(icone);
			android.text.SpannableStringBuilder resume = new android.text.SpannableStringBuilder(Langue.meteo(code));
			resume.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, resume.length(), 0);
			resume.setSpan(new android.text.style.RelativeSizeSpan(1.2f), 0, resume.length(), 0);
			resume.append("\n").append(Langue.f("max_min", Math.round(o.val(jours, "temperature_2m_max", i)), Math.round(o.val(jours, "temperature_2m_min", i))));
			android.widget.TextView tvResume = o.texte(resume, 15, Theme.texte, false);
			tvResume.setPadding((int) (14 * dp), 0, 0, 0);
			tvResume.setLayoutParams(new android.widget.LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			entete.addView(tvResume);
			contenu.addView(entete);
			
			// Tuiles de détails (2 par ligne)
			String[] directions = Langue.directions();
			double dir = o.val(jours, "wind_direction_10m_dominant", i);
			String sens = Double.isNaN(dir) ? "" : directions[(int) Math.round(dir / 45.0) % 8];
			String uv = Reglages.uniteVent(this);
			String[][] tuiles = {
				{"💧 " + Langue.t("proba_pluie"), o.nombre(o.val(jours, "precipitation_probability_max", i), " %")},
				{"🌧️ " + Langue.t("precip_cumul"), Double.isNaN(o.val(jours, "precipitation_sum", i)) ? "--" : String.format(java.util.Locale.US, "%.1f mm", o.val(jours, "precipitation_sum", i))},
				{"💨 " + Langue.t("vent_max") + " " + sens, o.nombre(o.val(jours, "wind_speed_10m_max", i), " " + uv)},
				{"🌬️ " + Langue.t("rafales"), o.nombre(o.val(jours, "wind_gusts_10m_max", i), " " + uv)},
				{"🌅 " + Langue.t("lever_soleil"), o.heure(jours.getJSONArray("sunrise").optString(i, ""))},
				{"🌇 " + Langue.t("coucher_soleil"), o.heure(jours.getJSONArray("sunset").optString(i, ""))},
				{"🔆 " + Langue.t("uv"), o.nombre(o.val(jours, "uv_index_max", i), "")},
			};
			for (int k = 0; k < tuiles.length; k += 2) {
				android.widget.LinearLayout rang = new android.widget.LinearLayout(this);
				rang.setOrientation(android.widget.LinearLayout.HORIZONTAL);
				for (int j = k; j < Math.min(k + 2, tuiles.length); j++) {
					android.widget.TextView t = o.tuile(tuiles[j][0], tuiles[j][1]);
					android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.MATCH_PARENT, 1f);
					lp.setMargins(j == k ? 0 : (int) (4 * dp), 0, j == k ? (int) (4 * dp) : 0, (int) (8 * dp));
					t.setLayoutParams(lp);
					rang.addView(t);
				}
				if (tuiles.length % 2 == 1 && k == tuiles.length - 1) {
					android.view.View vide = new android.view.View(this);
					android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(0, 1, 1f);
					lp.setMargins((int) (4 * dp), 0, 0, 0);
					vide.setLayoutParams(lp);
					rang.addView(vide);
				}
				contenu.addView(rang);
			}
			
			// Heure par heure pour ce jour
			org.json.JSONArray hTemps = heures.getJSONArray("time");
			org.json.JSONArray hTemp = heures.getJSONArray("temperature_2m");
			org.json.JSONArray hCode = heures.getJSONArray("weather_code");
			org.json.JSONArray hPluie = heures.optJSONArray("precipitation_probability");
			org.json.JSONArray hJour = heures.optJSONArray("is_day");
			android.widget.LinearLayout rangee = new android.widget.LinearLayout(this);
			rangee.setOrientation(android.widget.LinearLayout.HORIZONTAL);
			rangee.setPadding(0, (int) (4 * dp), 0, (int) (8 * dp));
			for (int k = 0; k < hTemps.length(); k++) {
				String t = hTemps.getString(k);
				if (!t.startsWith(date)) continue;
				android.widget.LinearLayout c = new android.widget.LinearLayout(this);
				c.setOrientation(android.widget.LinearLayout.VERTICAL);
				c.setGravity(android.view.Gravity.CENTER);
				c.setPadding((int) (8 * dp), (int) (10 * dp), (int) (8 * dp), (int) (10 * dp));
				c.setBackground(Theme.arrondi(Theme.carte, 18 * dp));
				android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams((int) (60 * dp), android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
				lp.setMargins(0, 0, (int) (6 * dp), 0);
				c.setLayoutParams(lp);
				android.widget.TextView th = o.texte(o.heure(t), 11, Theme.texte2, false);
				th.setGravity(android.view.Gravity.CENTER);
				c.addView(th);
				IconeMeteo ic = new IconeMeteo(this);
				ic.definir(hCode.optInt(k, 0), hJour == null || hJour.optInt(k, 1) == 1, !Theme.nuit);
				ic.setLayoutParams(new android.widget.LinearLayout.LayoutParams((int) (32 * dp), (int) (32 * dp)));
				c.addView(ic);
				android.widget.TextView tt = o.texte(Math.round(hTemp.optDouble(k, 0)) + "°", 14, Theme.texte, true);
				tt.setGravity(android.view.Gravity.CENTER);
				c.addView(tt);
				int pl = hPluie == null ? 0 : hPluie.optInt(k, 0);
				android.widget.TextView tp = o.texte(pl > 0 ? pl + "%" : " ", 10, Theme.ACCENT, false);
				tp.setGravity(android.view.Gravity.CENTER);
				c.addView(tp);
				rangee.addView(c);
			}
			if (rangee.getChildCount() > 0) {
				android.widget.TextView titreH = o.texte(Langue.t("heures_du_jour"), 15, Theme.texte, true);
				titreH.setPadding(0, (int) (12 * dp), 0, (int) (8 * dp));
				contenu.addView(titreH);
				android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(this);
				hs.setHorizontalScrollBarEnabled(false);
				hs.addView(rangee);
				contenu.addView(hs);
			}
			
			// Bouton Fermer
			android.widget.TextView fermer = o.texte(Langue.t("fermer"), 15, Theme.BLANC, true);
			fermer.setGravity(android.view.Gravity.CENTER);
			fermer.setPadding(0, (int) (14 * dp), 0, (int) (14 * dp));
			fermer.setBackground(Theme.arrondi(Theme.ACCENT, 18 * dp));
			android.widget.LinearLayout.LayoutParams lpF = new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
			lpF.setMargins(0, (int) (14 * dp), 0, 0);
			fermer.setLayoutParams(lpF);
			fermer.setOnClickListener(new android.view.View.OnClickListener() {
				@Override
				public void onClick(android.view.View v) {
					boite.dismiss();
				}
			});
			contenu.addView(fermer);
			
			Langue.convertir(contenu);
			if (Langue.rtl()) defil.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
			boite.setContentView(defil);
			android.view.Window fenetre = boite.getWindow();
			if (fenetre != null) {
				fenetre.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
				fenetre.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
				fenetre.setGravity(android.view.Gravity.BOTTOM);
				fenetre.setWindowAnimations(android.R.style.Animation_InputMethod);
				fenetre.setDimAmount(0.45f);
			}
			boite.show();
		} catch (Exception e) {
		}
	}
	
	
	public void _ouvrirReglages() {
		// ===== Réglages : unités, thème, langue (bouton ⚙️) =====
		final float dp = getResources().getDisplayMetrics().density;
		final String avantTemp = Reglages.temp(this);
		final String avantVent = Reglages.vent(this);
		final String avantTheme = Reglages.theme(this);
		final String avantLangue = Langue.choix(this);
		final String avantSaver = AtlasDataSaver.mode(this);
		// choix[0] = température, choix[1] = vent, choix[2] = thème, choix[3] = langue
		final String[] choix = {avantTemp, avantVent, avantTheme, avantLangue, avantSaver};
		
		android.widget.ScrollView defil = new android.widget.ScrollView(this);
		final android.widget.LinearLayout contenu = new android.widget.LinearLayout(this);
		contenu.setOrientation(android.widget.LinearLayout.VERTICAL);
		contenu.setPadding((int) (22 * dp), (int) (8 * dp), (int) (22 * dp), (int) (8 * dp));
		defil.addView(contenu);
		
		class Section {
			void titre(String t) {
				android.widget.TextView tv = new android.widget.TextView(MainActivity.this);
				tv.setText(t);
				tv.setTextSize(13);
				tv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
				tv.setTextColor(0xFF7A8499);
				tv.setPadding(0, (int) (16 * dp), 0, (int) (8 * dp));
				contenu.addView(tv);
			}
			
			/** Rangée de pastilles à choix unique. */
			void choix(String[] libelles, final String[] valeurs, final int indexChoix) {
				android.widget.LinearLayout rang = new android.widget.LinearLayout(MainActivity.this);
				rang.setOrientation(android.widget.LinearLayout.HORIZONTAL);
				final android.widget.TextView[] puces = new android.widget.TextView[valeurs.length];
				for (int i = 0; i < valeurs.length; i++) {
					final int k = i;
					android.widget.TextView p = new android.widget.TextView(MainActivity.this);
					p.setText(libelles[i]);
					p.setTextSize(13);
					p.setGravity(android.view.Gravity.CENTER);
					p.setMaxLines(2);
					p.setPadding((int) (6 * dp), (int) (10 * dp), (int) (6 * dp), (int) (10 * dp));
					android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.MATCH_PARENT, 1f);
					lp.setMargins(i == 0 ? 0 : (int) (3 * dp), 0, i == valeurs.length - 1 ? 0 : (int) (3 * dp), 0);
					p.setLayoutParams(lp);
					p.setOnClickListener(new android.view.View.OnClickListener() {
						@Override
						public void onClick(android.view.View v) {
							choix[indexChoix] = valeurs[k];
							styliser(puces, valeurs, indexChoix);
						}
					});
					puces[i] = p;
					rang.addView(p);
				}
				styliser(puces, valeurs, indexChoix);
				contenu.addView(rang);
			}
			
			void styliser(android.widget.TextView[] puces, String[] valeurs, int indexChoix) {
				for (int i = 0; i < puces.length; i++) {
					boolean actif = valeurs[i].equals(choix[indexChoix]);
					puces[i].setBackground(Theme.arrondi(actif ? Theme.ACCENT : 0xFFEEF2F8, 14 * dp));
					puces[i].setTextColor(actif ? Theme.BLANC : 0xFF1B2030);
					puces[i].setTypeface(actif ? android.graphics.Typeface.DEFAULT_BOLD : android.graphics.Typeface.DEFAULT);
				}
			}
		}
		Section s = new Section();
		
		s.titre("🌡️ " + Langue.t("unite_temperature"));
		s.choix(new String[]{"°C", "°F"}, new String[]{"c", "f"}, 0);
		s.titre("💨 " + Langue.t("unite_vent_titre"));
		s.choix(new String[]{Langue.t("unite_vent"), "m/s", "mph", "kn"}, new String[]{"kmh", "ms", "mph", "kn"}, 1);
		s.titre("🎨 " + Langue.t("theme_titre"));
		s.choix(new String[]{Langue.t("theme_auto"), "☀️ " + Langue.t("theme_clair"), "🌙 " + Langue.t("theme_sombre")}, new String[]{"auto", "clair", "sombre"}, 2);
		
		s.titre("Atlas Data Saver");
		s.choix(new String[]{AtlasDataSaver.tr("Désactivé", "Off"), AtlasDataSaver.tr("Automatique", "Automatic"),
			AtlasDataSaver.tr("Toujours", "Always")}, new String[]{AtlasDataSaver.OFF, AtlasDataSaver.AUTO, AtlasDataSaver.ON}, 4);
		TextView saverHelp = new TextView(this);
		saverHelp.setText(AtlasDataSaver.tr("Automatique sur les réseaux facturés au volume. Réutilise les données de moins de 30 min et ouvre la carte sur demande. Actualisation manuelle et fréquence des alertes inchangées.",
			"Automatic on metered networks. Reuses data less than 30 min old and opens maps on demand. Manual refresh and alert frequency unchanged."));
		saverHelp.setTextSize(13);
		saverHelp.setTextColor(0xFF626D80);
		saverHelp.setPadding(0, (int)(8 * dp), 0, 0);
		contenu.addView(saverHelp);

		// Langue : liste des 40 langues + langue du téléphone
		s.titre("🌐 " + Langue.t("langue_titre"));
		final android.widget.TextView langue = new android.widget.TextView(this);
		class NomLangue {
			String nom(String code) {
				if (code.isEmpty()) return Langue.t("langue_systeme");
				for (int i = 0; i < Langue.CODES.length; i++) if (Langue.CODES[i].equals(code)) return Langue.NOMS[i];
				return code;
			}
		}
		final NomLangue nl = new NomLangue();
		langue.setText(nl.nom(choix[3]) + "   ▾");
		langue.setTextSize(15);
		langue.setTextColor(0xFF1B2030);
		langue.setPadding((int) (16 * dp), (int) (12 * dp), (int) (16 * dp), (int) (12 * dp));
		langue.setBackground(Theme.arrondi(0xFFEEF2F8, 14 * dp));
		langue.setOnClickListener(new android.view.View.OnClickListener() {
			@Override
			public void onClick(android.view.View v) {
				final String[] noms = new String[Langue.CODES.length + 1];
				final String[] codes = new String[Langue.CODES.length + 1];
				noms[0] = "📱 " + Langue.t("langue_systeme");
				codes[0] = "";
				int coche = 0;
				for (int i = 0; i < Langue.CODES.length; i++) {
					noms[i + 1] = Langue.NOMS[i];
					codes[i + 1] = Langue.CODES[i];
					if (Langue.CODES[i].equals(choix[3])) coche = i + 1;
				}
				new android.app.AlertDialog.Builder(MainActivity.this)
				.setTitle("🌐 " + Langue.t("langue_titre"))
				.setSingleChoiceItems(noms, coche, new android.content.DialogInterface.OnClickListener() {
					@Override
					public void onClick(android.content.DialogInterface d, int w) {
						choix[3] = codes[w];
						langue.setText(nl.nom(choix[3]) + "   ▾");
						d.dismiss();
					}
				})
				.show();
			}
		});
		contenu.addView(langue);
		
		// Raccourci vers les alertes
		s.titre("🔔 " + Langue.t("alertes_titre"));
		android.widget.TextView alertes = new android.widget.TextView(this);
		alertes.setText(Langue.t("alertes_titre") + "   ›");
		alertes.setTextSize(15);
		alertes.setTextColor(0xFF1B2030);
		alertes.setPadding((int) (16 * dp), (int) (12 * dp), (int) (16 * dp), (int) (12 * dp));
		alertes.setBackground(Theme.arrondi(0xFFEEF2F8, 14 * dp));
		alertes.setOnClickListener(new android.view.View.OnClickListener() {
			@Override
			public void onClick(android.view.View v) {
				_reglerAlertes();
			}
		});
		contenu.addView(alertes);
		
		new android.app.AlertDialog.Builder(this)
		.setTitle("⚙️ " + Langue.t("reglages"))
		.setView(defil)
		.setNegativeButton(Langue.t("annuler"), null)
		.setPositiveButton(android.R.string.ok, new android.content.DialogInterface.OnClickListener() {
			@Override
			public void onClick(android.content.DialogInterface d, int w) {
				Reglages.enregistrer(getApplicationContext(), choix[0], choix[1], choix[2], choix[3]);
				AtlasDataSaver.setMode(getApplicationContext(), choix[4]);
				if (!choix[3].equals(avantLangue)) {
					// Nouvelle langue : on relance l'écran
					Langue.init(getApplicationContext());
					recreate();
					return;
				}
				if (!choix[0].equals(avantTemp) || !choix[1].equals(avantVent)) {
					// Nouvelles unités : on recharge les données
					_actualiser();
				} else if (!choix[4].equals(avantSaver)) {
					// Apply the new mode without relying on an older in-flight response.
					if (AtlasDataSaver.active(MainActivity.this)) {
						if (!displayedPayload.isEmpty()) _afficherMeteo(displayedPayload);
					} else {
						_actualiser();
					}
				} else if (!choix[2].equals(avantTheme)) {
					String cache = displayedPayload;
					if (!cache.isEmpty()) {
						_afficherMeteo(cache);
					} else {
						Theme.appliquer("sombre".equals(choix[2]));
						_appliquerTheme();
					}
				}
			}
		})
		.show();
	}
	
	
	private void _afficherRadarSurDemande(final String raw) {
		_masquerRadarHorsConnexion();
		linear_radar.removeAllViews();
		try {
			JSONObject packet = new JSONObject(raw);
			final double lat = packet.getDouble("latitude");
			final double lon = packet.getDouble("longitude");
			if (AtlasOffline.disconnected(this)) return;
			final float dp = getResources().getDisplayMetrics().density;
			textview_titre_radar.setVisibility(View.VISIBLE);
			linear_radar.setVisibility(View.VISIBLE);
			TextView open = new TextView(this);
			open.setText(AtlasDataSaver.tr("Ouvrir la carte de pluie", "Open rain map") + "\n"
				+ AtlasDataSaver.tr("Chargement Internet uniquement sur demande", "Loads online only when requested"));
			open.setTextSize(15);
			open.setGravity(Gravity.CENTER);
			open.setTextColor(Theme.texte);
			open.setPadding((int)(16 * dp), (int)(20 * dp), (int)(16 * dp), (int)(20 * dp));
			open.setBackground(Theme.arrondi(Theme.tuile, 18 * dp));
			open.setOnClickListener(v -> {
				if (AtlasOffline.disconnected(MainActivity.this)) {
					Toast.makeText(MainActivity.this, AtlasDataSaver.tr("Connexion Internet nécessaire", "Internet connection required"), Toast.LENGTH_SHORT).show();
					return;
				}
				Radar.pleinEcran(MainActivity.this, lat, lon, Theme.nuit);
			});
			linear_radar.addView(open, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		} catch (Exception ignored) {
			_masquerRadarHorsConnexion();
		}
	}

	public void _afficherRadar(final String _donnees) {
		// ===== Carte de pluie animée (prévision 12 h / radar 2 h) =====
		try {
			final float dp = getResources().getDisplayMetrics().density;
			org.json.JSONObject paquet = new org.json.JSONObject(_donnees);
			final double la = paquet.optDouble("latitude", latitude);
			final double lo = paquet.optDouble("longitude", longitude);
			if (la == 0 && lo == 0) return;
			textview_titre_radar.setVisibility(android.view.View.VISIBLE);
			linear_radar.setVisibility(android.view.View.VISIBLE);
			android.webkit.WebView carte = linear_radar.getChildCount() > 0 && linear_radar.getChildAt(0) instanceof android.webkit.WebView
			? (android.webkit.WebView) linear_radar.getChildAt(0) : null;
			linear_radar.setTag(new double[]{la, lo});
			if (carte != null) {
				// Carte déjà créée : on la déplace simplement
				Radar.deplacer(carte, la, lo, Theme.nuit);
				return;
			}
			linear_radar.removeAllViews();
			linear_radar.setClipToOutline(true);
			carte = Radar.creer(this, la, lo, Theme.nuit, true);
			carte.setLayoutParams(new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, (int) (320 * dp)));
			linear_radar.addView(carte);
			
			android.widget.TextView plein = new android.widget.TextView(this);
			plein.setText("⤢  " + Langue.t("plein_ecran"));
			plein.setTextSize(14);
			plein.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
			plein.setTextColor(Theme.ACCENT);
			plein.setGravity(android.view.Gravity.CENTER);
			plein.setPadding(0, (int) (12 * dp), 0, (int) (12 * dp));
			plein.setOnClickListener(new android.view.View.OnClickListener() {
				@Override
				public void onClick(android.view.View v) {
					Finitions.vibrer(v);
					double[] pos = (double[]) linear_radar.getTag();
					Radar.pleinEcran(MainActivity.this, pos[0], pos[1], Theme.nuit);
				}
			});
			linear_radar.addView(plein);
		} catch (Exception e) {
			textview_titre_radar.setVisibility(android.view.View.GONE);
			linear_radar.setVisibility(android.view.View.GONE);
		}
	}
	
}