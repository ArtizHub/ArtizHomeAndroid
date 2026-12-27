# install fastlane via bundle
# cd fastlane
# bundle config set path fastlane
# bundle install 
# bundle exec fastlane add_plugin huawei_appgallery_connect

# run fastlane
# bundle exec fastlane 

# update fastlane
# bundle update fastlane

# update plugins
# bundle exec fastlane update_plugins

FDROID_ABI_VERSION_CODES = { "armeabi-v7a" => 1, "arm64-v8a" => 2, "x86" => 3, "x86_64" => 4 }.freeze

BUNDLE_PATH = "app/build/outputs/bundle/gplayRelease/app-gplay-release.aab"

default_platform(:android)

ENV['SUPPLY_UPLOAD_MAX_RETRIES']='10'

platform :android do
    desc "Build ABI APKs for F-Droid in app/build/fdroid/"
    lane :buildFdroid do
        gradle(
            task: ":app:assembleGenericRelease",
            flags: "--init-script fastlane/fdroid.init.gradle",
            properties: { "fdroidAbiSplit" => true }
        )
    end

    desc "Upload Alpha version to play store"
	lane :uploadAlphaToPlayStore do |options|
		upload_to_play_store(
			skip_upload_images: true,
			skip_upload_aab: true,
			skip_upload_changelogs: true,
			skip_upload_metadata: true,
			skip_upload_screenshots: true,
			track: 'alpha',
			apk: "/home/androiddaily/apks-#{APP}/android-#{APP}-" + options[:version] + ".apk",
		)
	end

	desc "Read versions from git and gradle.properties"
    private_lane :getVersionInfo do
        versionBase = File.read("../gradle.properties")[/^appVersionCodeBase=(\d+)/, 1].to_i
        versionNameBase = File.read("../gradle.properties")[/^appVersionName=(.*)/, 1]
        commitCount = `git rev-list --count HEAD`.strip.to_i
        { "versionCode" => versionBase + commitCount, "versionName" => "#{versionNameBase}.#{commitCount}" }
    end

    desc "Generate F-Droid versionCode per ABI, must match fdroid.init.gradle"
    private_lane :fdroidAbiVersionCodes do |options|
        FDROID_ABI_VERSION_CODES.transform_values { |abiCode| options[:versionCode] * 10 + abiCode }
    end
	
	desc "Build app bundle"
	private_lane :buildBundle do
		gradle(
			task: 'bundle',
			flavor: 'Gplay',
			build_type: 'Release',
			print_command: false,
			properties: GRADLE_SIGNING_PROPERTIES
		)
	end
	
	desc "Build signed APK"
	private_lane :SignedRelease do |options|
		gradle(
			task: 'assemble',
			flavor: options[:flavor],
			build_type: 'Release',
			print_command: false,
			properties: defined?(APK_SIGNING_PROPERTIES) ? APK_SIGNING_PROPERTIES : GRADLE_SIGNING_PROPERTIES
			)
			
		sh("mv ../app/build/outputs/apk/#{options[:flavor]}/release/*.apk ../release/nextcloud-#{APP}-#{options[:flavor]}-#{options[:versionCode]}.apk")
	end
	
	desc "Build all APKs"
	private_lane :buildAPKs do |options|
		SignedRelease(flavor: "generic", versionCode: options[:code])
		SignedRelease(flavor: "gplay", versionCode: options[:code])
		
		if APP == "files"
			SignedRelease(flavor: "huawei", versionCode: options[:code])
		end
	end
	
	desc "Create release tag"
	private_lane :tag do |options|
		tagName = options[:name]
		add_git_tag(
		  tag: tagName,
		  sign: true
		)
		push_git_tags(tag: tagName)
	end

	desc "Upload release artifacts to Google Play"
	private_lane :uploadToPlayStore do |options|
		upload_to_play_store(
			skip_upload_images: true,
			skip_upload_apk: true,
			track: options[:track],
			aab: BUNDLE_PATH
		)
	end
		
	desc "Check if release artifacts exist"
	private_lane :checkArtifactsExist do
		if !File.exist?("../#{BUNDLE_PATH}")
			UI.user_error!("Bundle not found at #{BUNDLE_PATH}")
		end
	end
	
	desc "Show versions and prompt for confirmation"
	private_lane :preReleaseChecks do |options|
		versionInfo = options[:versionInfo]
		tagName = options[:tagName]
		currentBranch = git_branch()
		text = "Version code: #{versionInfo["versionCode"]}\n" +
				"Version name: #{versionInfo["versionName"]}\n" +
				"Current branch: #{currentBranch}\n" +
				"Version type: #{options[:type]}\n" +
				"Tag: #{tagName}\n" +
				"Track: #{options[:track]}\n" +
				"Prerelease: #{options[:isPrerelease]}"
		promptYesNo(text: text)
	end

	private_lane :createGithubRelease do |options|
		set_github_release(
			repository_name: REPO,
			api_token: ENV["FASTLANE_NEXTCLOUD_GITHUB_API_TOKEN"],
			name: options[:name],
			is_prerelease: options[:isPrerelease],
			tag_name: options[:tag],
			description: (File.read("metadata/android/en-US/changelogs/#{options[:versionCode]}.txt") rescue "No changelog provided"),
			upload_assets: Dir.glob(File.expand_path("../release/*.apk"))
		)
	end
	
	private_lane :uploadToHuawei do |options|
		if APP == "files" && options[:isPrerelease] == false
			huawei_appgallery_connect(
				client_id: ENV["FASTLANE_NEXTCLOUD_HUAWEI_CLIENT_ID"],
				client_secret: ENV["FASTLANE_NEXTCLOUD_HUAWEI_CLIENT_SECRET"],
				app_id: ENV["FASTLANE_NEXTCLOUD_HUAWEI_APP_ID"],
				apk_path: "release/nextcloud-#{APP}-huawei-#{options[:versionCode]}.apk",
				submit_for_review: true,
				delay_before_submit_for_review: 30,
			)
		end
	end
end

private_lane :promptYesNo do |options|
    puts "\n" + options[:text]
    answer = prompt(text: "is this okay?", boolean: true)
    if !answer
        UI.user_error!("Aborting")
    end
end
