package io.github.batutamonio.gautoestado.adapters

import android.view.View
import android.view.ViewGroup
import androidx.viewpager.widget.PagerAdapter
import io.github.batutamonio.gautoestado.activities.MainActivity
import io.github.batutamonio.gautoestado.databinding.FragmentExcepcionesBinding
import io.github.batutamonio.gautoestado.databinding.FragmentSemanaBinding
import io.github.batutamonio.gautoestado.databinding.FragmentTiposBinding
import io.github.batutamonio.gautoestado.fragments.MyViewPagerFragment
import io.github.batutamonio.gautoestado.helpers.TAB_EXCEPCIONES
import io.github.batutamonio.gautoestado.helpers.TAB_SEMANA
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor

class ViewPagerAdapter(private val activity: MainActivity) : PagerAdapter() {
    private val fragmentos = HashMap<Int, MyViewPagerFragment>()

    override fun instantiateItem(container: ViewGroup, position: Int): Any {
        val inflater = activity.layoutInflater
        val fragmento: MyViewPagerFragment = when (position) {
            TAB_SEMANA -> FragmentSemanaBinding.inflate(inflater, container, false).root
            TAB_EXCEPCIONES -> FragmentExcepcionesBinding.inflate(inflater, container, false).root
            else -> FragmentTiposBinding.inflate(inflater, container, false).root
        }
        fragmentos[position] = fragmento
        container.addView(fragmento)
        fragmento.setupColors(activity.getProperTextColor(), activity.getProperPrimaryColor())
        fragmento.mostrar(activity.datos)
        return fragmento
    }

    override fun destroyItem(container: ViewGroup, position: Int, item: Any) {
        fragmentos.remove(position)
        container.removeView(item as View)
    }

    override fun getCount() = 3

    override fun isViewFromObject(view: View, item: Any) = view == item

    fun todos(): Collection<MyViewPagerFragment> = fragmentos.values

    fun en(posicion: Int) = fragmentos[posicion]
}
