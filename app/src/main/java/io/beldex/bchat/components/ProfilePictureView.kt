package io.beldex.bchat.components

import android.content.Context
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.RelativeLayout
import kotlin.math.roundToInt
import androidx.annotation.DimenRes
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import com.beldex.libbchat.avatars.ContactColors
import com.beldex.libbchat.avatars.ProfileContactPhoto
import com.beldex.libbchat.avatars.ResourceContactPhoto
import com.beldex.libbchat.messaging.contacts.Contact
import com.beldex.libbchat.utilities.Address
import com.beldex.libbchat.utilities.TextSecurePreferences
import com.beldex.libbchat.utilities.recipients.Recipient
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import io.beldex.bchat.compose_utils.SECRET_GROUP_BADGE_ASPECT
import io.beldex.bchat.compose_utils.SECRET_GROUP_BADGE_LEFT_FRACTION
import io.beldex.bchat.compose_utils.SECRET_GROUP_BADGE_TOP_FRACTION
import io.beldex.bchat.compose_utils.SECRET_GROUP_BADGE_WIDTH_FRACTION
import io.beldex.bchat.compose_utils.SECRET_GROUP_TILE_FRACTION
import io.beldex.bchat.compose_utils.hasProfilePhoto
import io.beldex.bchat.dependencies.DatabaseComponent
import io.beldex.bchat.util.AvatarPlaceholderGenerator.generate
import io.beldex.bchat.R
import io.beldex.bchat.databinding.ViewProfilePictureBinding
import com.bumptech.glide.RequestManager;

class ProfilePictureView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : RelativeLayout(context, attrs) {
    private val binding: ViewProfilePictureBinding by lazy { ViewProfilePictureBinding.bind(this) }

    lateinit var glide: RequestManager
    var publicKey: String? = null
    var displayName: String? = null
    var additionalPublicKey: String? = null
    var additionalDisplayName: String? = null
    var isLarge = false
    private var isEditGroup = false

    private val profilePicturesCache = mutableMapOf<String, String?>()
    private val profilePicturesCacheWithBnsTag = mutableMapOf<String, String?>()
    private val resourcePadding by lazy {
        context.resources.getDimensionPixelSize(R.dimen.normal_padding).toFloat()
    }
    private val unknownOpenGroupDrawable by lazy {
        ResourceContactPhoto(R.drawable.ic_notification_)
            .asDrawable(context, ContactColors.UNKNOWN_COLOR.toConversationColor(context), false, resourcePadding)
    }


    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || isLarge) return
        val density = resources.displayMetrics.density
        val avatarSize = minOf(w, h)
        val tagSize = (avatarSize * 0.43f).coerceIn(12 * density, 20 * density).roundToInt()
        val groupTagSize = (avatarSize * 0.3f).coerceIn(10 * density, 14 * density).roundToInt()
        val inside = avatarSize < 30 * density
        listOf(
            binding.singleModeBnsVerifiedTagImageView to tagSize,
            binding.singleModeBnsVerifiedTagGroupImageView to groupTagSize
        ).forEach { (tag, tagSize) ->
            val overhang = if (inside) 0 else -(tagSize * 0.2f).roundToInt()
            val params = tag.layoutParams as LayoutParams
            if (params.width != tagSize || params.marginEnd != overhang) {
                params.width = tagSize
                params.height = tagSize
                params.marginEnd = overhang
                params.bottomMargin = overhang
                tag.post { tag.layoutParams = params }
            }
        }
    }

    // region Updating
    
    fun update(recipient: Recipient,groupImage: Boolean = false, fromEditGroup : Boolean= false) {
        fun getUserDisplayName(publicKey: String): String {
            val contact = DatabaseComponent.get(context).bchatContactDatabase().getContactWithBchatID(publicKey)
            return contact?.displayName(Contact.ContactContext.REGULAR, context) ?: publicKey
        }

        fun isOpenGroupWithProfilePicture(recipient: Recipient): Boolean {
            return recipient.isOpenGroupRecipient && recipient.groupAvatarId != null
        }

        if (recipient.isGroupRecipient && !isOpenGroupWithProfilePicture(recipient)) {
            val members = DatabaseComponent.get(context).groupDatabase()
                    .getGroupMemberAddresses(recipient.address.toGroupString(), true)
                    .sorted()
                    .take(2)
                    .toMutableList()
            /*val pk = members.getOrNull(0)?.serialize() ?: ""*/
            publicKey = recipient.address.toString() ?: ""
            displayName = recipient.name ?: ""
            val apk = members.getOrNull(1)?.serialize() ?: ""
            additionalPublicKey = apk
            additionalDisplayName = getUserDisplayName(apk)
            isEditGroup = fromEditGroup
        } else {
            val publicKey = recipient.address.toString()
            this.publicKey = publicKey
            displayName = getUserDisplayName(publicKey)
            additionalPublicKey = null
        }
        update(displayName,groupImage, isSecretGroup = recipient.isClosedGroupRecipient)
    }

    private fun getUserIsBNSHolderStatus(publicKey: String): Boolean? {
        if (publicKey == TextSecurePreferences.getLocalNumber(context)) {
            return !TextSecurePreferences.getIsBNSHolder(context).isNullOrEmpty()
        }
        val contact = DatabaseComponent.get(context).bchatContactDatabase().getContactWithBchatID(publicKey)
        return contact?.isBnsHolder
    }

    fun update(displayName: String? = publicKey,groupImage:Boolean = false, isSecretGroup: Boolean = false) {
        val publicKey = publicKey ?: return
        val additionalPublicKey = additionalPublicKey
        val isBnsHolder = getUserIsBNSHolderStatus(publicKey)?:false
        if(isEditGroup){
            setProfilePictureIfNeeded(binding.editGroupdoubleModeImageView1, publicKey, displayName, R.dimen.small_profile_picture_size)
            binding.editGroupdoubleModeImageView2.visibility = View.VISIBLE
            binding.editGroupdoubleModeImageViewContainer.visibility = View.VISIBLE
        }else{
            glide.clear(binding.editGroupdoubleModeImageView1)
            binding.editGroupdoubleModeImageView2.visibility = View.INVISIBLE
            binding.editGroupdoubleModeImageViewContainer.visibility = View.INVISIBLE
        }
        if (additionalPublicKey != null) {
            if(!isSecretGroup){
                setProfilePictureIfNeeded(binding.doubleModeSocialGroupImageView1, publicKey, displayName, R.dimen.small_profile_picture_size)
                binding.doubleModeImageViewContainer.visibility = View.INVISIBLE
                binding.doubleModeSocialGroupImageViewContainer.visibility = View.VISIBLE
            }else{
                val showBackLayer = !hasProfilePhoto(context, publicKey)
                val fullSize = resources.getDimensionPixelSize(R.dimen.medium_profile_picture_size)
                val tileSize = if (showBackLayer) (fullSize * SECRET_GROUP_TILE_FRACTION).roundToInt() else fullSize
                binding.doubleModeBackLayer.isVisible = showBackLayer
                binding.doubleModeImageView2.setImageResource(
                    if (showBackLayer) R.drawable.ic_secret_group_default_badge else R.drawable.ic_secret_group_profile
                )
                val density = resources.displayMetrics.density
                val badgeOverhang = -density.roundToInt()
                val badgeWidth = (fullSize * SECRET_GROUP_BADGE_WIDTH_FRACTION).roundToInt()
                val badgeHeight = (badgeWidth * SECRET_GROUP_BADGE_ASPECT).roundToInt()
                binding.doubleModeImageView2.updateLayoutParams<RelativeLayout.LayoutParams> {
                    if (showBackLayer) {
                        // Figma default avatar: the badge sits on the back layer's bottom-right corner.
                        width = badgeWidth
                        height = badgeHeight
                        marginEnd = fullSize - (fullSize * SECRET_GROUP_BADGE_LEFT_FRACTION).roundToInt() - badgeWidth
                        bottomMargin = fullSize - (fullSize * SECRET_GROUP_BADGE_TOP_FRACTION).roundToInt() - badgeHeight
                    } else {
                        width = (16 * density).roundToInt()
                        height = (16 * density).roundToInt()
                        marginEnd = badgeOverhang
                        bottomMargin = badgeOverhang
                    }
                }
                binding.doubleModeImageView1.updateLayoutParams { width = tileSize; height = tileSize }
                setProfilePictureIfNeeded(binding.doubleModeImageView1, publicKey, displayName, R.dimen.small_profile_picture_size)
                //setProfilePictureIfNeeded(binding.doubleModeImageView2, additionalPublicKey, additionalDisplayName, R.dimen.small_profile_picture_size)
                binding.doubleModeImageView2.isVisible = isSecretGroup
                binding.doubleModeImageViewContainer.visibility = View.VISIBLE
                binding.doubleModeSocialGroupImageViewContainer.visibility = View.INVISIBLE
            }
        } else {
            Log.d("beldex","else 1")
            glide.clear(binding.doubleModeImageView1)
            glide.clear(binding.doubleModeSocialGroupImageView1)
            //glide.clear(binding.doubleModeImageView2)
            binding.doubleModeImageView2.visibility = View.INVISIBLE
            binding.doubleModeImageViewContainer.visibility = View.INVISIBLE
            binding.doubleModeSocialGroupImageViewContainer.visibility = View.INVISIBLE
        }
        if (additionalPublicKey == null && !isLarge) {
            Log.d("beldex","if 2")
            if(isBnsHolder){
                setProfilePictureIfNeeded(binding.singleModeWithTagImageView, publicKey, displayName, R.dimen.medium_profile_picture_size,true)
                if(groupImage){
                    binding.singleModeBnsVerifiedTagGroupImageView.visibility = View.VISIBLE
                    binding.singleModeBnsVerifiedTagImageView.visibility = View.INVISIBLE
                }else{
                    binding.singleModeBnsVerifiedTagImageView.visibility = View.VISIBLE
                    binding.singleModeBnsVerifiedTagGroupImageView.visibility = View.INVISIBLE
                }
                binding.singleModeWithTagContainer.visibility = View.VISIBLE
                glide.clear(binding.singleModeImageView)
                binding.singleModeImageView.visibility = View.INVISIBLE
            }else{
                setProfilePictureIfNeeded(binding.singleModeImageView, publicKey, displayName, R.dimen.medium_profile_picture_size)
                binding.singleModeImageView.visibility = View.VISIBLE
                glide.clear(binding.singleModeWithTagImageView)
                binding.singleModeBnsVerifiedTagGroupImageView.visibility = View.INVISIBLE
                binding.singleModeBnsVerifiedTagImageView.visibility = View.INVISIBLE
                binding.singleModeWithTagContainer.visibility = View.INVISIBLE
            }
        } else {
            Log.d("beldex","else 2")
            glide.clear(binding.singleModeImageView)
            binding.singleModeImageView.visibility = View.INVISIBLE
            glide.clear(binding.singleModeWithTagImageView)
            binding.singleModeBnsVerifiedTagImageView.visibility = View.INVISIBLE
            binding.singleModeWithTagContainer.visibility = View.INVISIBLE
        }
        if (additionalPublicKey == null && isLarge) {
            Log.d("beldex","if 3")
            if(isBnsHolder) {
                setProfilePictureIfNeeded(binding.largeSingleModeWithTagImageView, publicKey, displayName, R.dimen.large_profile_picture_size)
                binding.largeSingleModeBnsVerifiedTagImageView.visibility = View.VISIBLE
                binding.largeSingleModeWithTagContainer.visibility = View.VISIBLE
                glide.clear(binding.largeSingleModeImageView)
                binding.largeSingleModeImageView.visibility = View.INVISIBLE
            }else{
                setProfilePictureIfNeeded(binding.largeSingleModeImageView, publicKey, displayName, R.dimen.large_profile_picture_size)
                binding.largeSingleModeImageView.visibility = View.VISIBLE
                glide.clear(binding.largeSingleModeWithTagImageView)
                binding.largeSingleModeBnsVerifiedTagImageView.visibility = View.INVISIBLE
                binding.largeSingleModeWithTagContainer.visibility = View.INVISIBLE
            }
        } else {
            Log.d("beldex","else 3")
            glide.clear(binding.largeSingleModeImageView)
            binding.largeSingleModeImageView.visibility = View.INVISIBLE
            glide.clear(binding.largeSingleModeWithTagImageView)
            binding.largeSingleModeBnsVerifiedTagImageView.visibility = View.INVISIBLE
            binding.largeSingleModeWithTagContainer.visibility = View.INVISIBLE
        }
    }
    private fun setupDefaultProfileView(publicKey: String, displayName: String?): Drawable {
        return generate(context,128, publicKey, displayName)
    }

    private fun setProfilePictureIfNeeded(imageView: ImageView, publicKey: String, displayName: String?, @DimenRes sizeResId: Int, isBnsTag:Boolean = false) {
        if (publicKey.isNotEmpty()) {
            val recipient = Recipient.from(context, Address.fromSerialized(publicKey), false)
            val pictureKey = "${recipient.profileAvatar}|$displayName"
            if(isBnsTag) {
                if (profilePicturesCacheWithBnsTag[publicKey] == pictureKey) {
                    return
                }
            }else {
                if (profilePicturesCache[publicKey] == pictureKey) {
                    return
                }
            }
            val signalProfilePicture = recipient.contactPhoto
            val avatar = (signalProfilePicture as? ProfileContactPhoto)?.avatarObject

            if (signalProfilePicture != null && avatar != "0" && avatar != "") {
                glide.clear(imageView)
                val defaultAvatar = setupDefaultProfileView(publicKey, displayName)
                glide.load(signalProfilePicture)
                    .placeholder(defaultAvatar)
                    .error(defaultAvatar)
                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                    .transform(CenterCrop())
                    .into(imageView)
            } else if (recipient.isOpenGroupRecipient && recipient.groupAvatarId == null) {
                glide.clear(imageView)
                imageView.setImageDrawable(unknownOpenGroupDrawable)

            } else {
                val placeholder = setupDefaultProfileView(publicKey, displayName)
                glide.clear(imageView)
                glide.load(placeholder)
                    .placeholder(placeholder)
                    .diskCacheStrategy(DiskCacheStrategy.NONE).transform(CenterCrop()).into(imageView)
            }
            if(isBnsTag){
                profilePicturesCacheWithBnsTag[publicKey] = pictureKey
            }else {
                profilePicturesCache[publicKey] = pictureKey
            }
        } else {
            imageView.setImageDrawable(null)
        }
    }

    fun recycle() {
        profilePicturesCache.clear()
        profilePicturesCacheWithBnsTag.clear()
    }
    // endregion
}
